package com.macuguita.mod_assembler.client.impl.font;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.macuguita.mod_assembler.client.impl.GuiScales;
import com.mojang.logging.LogUtils;
import imgui.ImFont;
import imgui.ImFontAtlas;
import imgui.ImFontConfig;
import imgui.ImFontGlyph;
import imgui.ImVec2;
import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.type.ImInt;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;
import org.slf4j.Logger;

/**
 * Keeps Dear ImGui's font texture in step with the fonts in use.
 *
 * <p>Dear ImGui puts all characters of all fonts into one texture, which can only be built as a whole and between
 * frames:
 * <pre>
 * 1. fonts and fallbacks are noted down as they are first asked for
 * 2. before the next frame, their files are read and the texture is built anew
 * 3. after resources reload, it is built anew only if a file changed
 * 4. Minecraft's font, once asked for, is copied into it picture by picture at the current GUI scale
 * </pre>
 *
 * <p>The texture only has to hold how opaque each pixel is, so it is uploaded with one byte per pixel instead of the
 * four Dear ImGui's backend would use, where the graphics card can present it as white. Until something asks for a
 * font or fallback, Dear ImGui's texture is left alone. Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiFontAtlas {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Each takes room in the texture, so this many means sizes are being made up on the fly
    private static final int MAX_FONTS = 32;
    private static final float DEFAULT_FONT_SIZE = 13.0F;
    // Every character Dear ImGui can hold, as pairs of first and last, ended by zero. Fonts skip those they lack.
    private static final short[] ALL_CHARACTERS = {0x20, (short) 0xFFFF, 0};
    // Shows a texture with a single channel as white of that opacity
    private static final int[] ALPHA_AS_WHITE = {GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_RED};
    // How TrueType and OpenType files and collections of them begin
    private static final int[] SIGNATURES = {0x00010000, 0x74727565, 0x4F54544F, 0x74746366};

    private static final Set<ImGuiFontImpl> FONTS = new LinkedHashSet<>();
    // Each fallback with the characters wanted from it, in the order they were added
    private static final Map<ResourceLocation, short[]> FALLBACKS = new LinkedHashMap<>();
    private static final Map<ImGuiFontImpl, ImFont> LOADED = new HashMap<>();
    // The contents the texture was built from; files that could not be used are left out
    private static final Map<ResourceLocation, byte[]> FILES = new HashMap<>();

    // The pictures Minecraft's font was built from
    private static final Map<Integer, MinecraftGlyphs.Glyph> GLYPHS = new LinkedHashMap<>();
    private static final int MINECRAFT_ATLAS_WIDTH = 2048;

    private static boolean outdated;
    private static boolean reloaded;
    private static boolean minecraftWanted;
    private static float builtDensity;
    private static int builtScale;
    // Minecraft's font, while it is loaded
    @Nullable
    private static ImFont minecraft;
    // The font texture uploaded here, or 0 while the backend's own is in use
    private static int texture;

    private ImGuiFontAtlas() {}

    public static void addFallback(ResourceLocation file) {
        add(file, ALL_CHARACTERS);
    }

    public static void addFallback(ResourceLocation file, short[] glyphRanges) {
        add(file, checkRanges(glyphRanges));
    }

    private static void add(ResourceLocation file, short[] ranges) {
        if (FALLBACKS.putIfAbsent(file, ranges) == null) outdated = true;
    }

    // A copy ended by zero. Dear ImGui reads until that zero, so a wrong list would have it read past the end
    private static short[] checkRanges(short[] ranges) {
        int length = ranges.length;

        if (length > 0 && ranges[length - 1] == 0) length--;

        if (length == 0 || length % 2 != 0) {
            throw new IllegalArgumentException("Glyph ranges must be pairs of first and last character");
        }

        for (int i = 0; i < length; i += 2) {
            if (ranges[i] == 0 || Short.toUnsignedInt(ranges[i]) > Short.toUnsignedInt(ranges[i + 1])) {
                throw new IllegalArgumentException("Invalid glyph range at index " + i);
            }
        }

        return Arrays.copyOf(ranges, length + 1);
    }

    static Optional<ImFont> get(ImGuiFontImpl font) {
        if (!FONTS.contains(font)) {
            if (FONTS.size() >= MAX_FONTS) {
                throw new IllegalStateException("More than " + MAX_FONTS + " fonts in use, adding " + font);
            }

            FONTS.add(font);
            outdated = true;
        }

        return Optional.ofNullable(LOADED.get(font));
    }

    static Optional<ImFont> minecraft() {
        if (!minecraftWanted) {
            minecraftWanted = true;
            outdated = true;
        }

        return Optional.ofNullable(minecraft);
    }

    public static void markReloaded() {
        reloaded = true;
    }

    // Between frames, once the backends know the size of the framebuffer
    public static void update(ImGuiImplGl3 backend) {
        if (FONTS.isEmpty() && FALLBACKS.isEmpty() && !minecraftWanted) return;

        // Resources are not settled while they reload
        if (Minecraft.getInstance().getOverlay() != null) return;

        if (reloaded) {
            reloaded = false;
            // A rebuild that is already due reads the files anyway
            if (!outdated) outdated = filesChanged() || glyphsChanged();
        }

        // Characters are rasterized at the resolution of the framebuffer
        float density = GuiScales.framebufferScale();

        // Minecraft's font is copied at a whole number of framebuffer pixels per GUI pixel, which keeps it sharp
        int scale = minecraftWanted ? Math.max(1, Math.round(GuiScales.guiPixel() * density)) : 0;

        if (!outdated && density == builtDensity && scale == builtScale) return;

        outdated = false;
        builtDensity = density;
        builtScale = scale;
        build(backend, density);
    }

    private static void build(ImGuiImplGl3 backend, float density) {
        FILES.clear();
        FILES.putAll(readFiles());
        LOADED.clear();

        ImFontAtlas atlas = ImGui.getIO().getFonts();
        atlas.clear();
        minecraft = null;
        GLYPHS.clear();
        atlas.setTexDesiredWidth(0);
        // The first font is the one used when none is pushed
        atlas.addFontDefault();
        addFallbacks(atlas, DEFAULT_FONT_SIZE, density);

        for (ImGuiFontImpl font : FONTS) {
            byte[] data = FILES.get(font.file());

            if (data == null) continue;

            LOADED.put(font, add(atlas, data, font.size(), density, false, ALL_CHARACTERS));
            addFallbacks(atlas, font.size(), density);
        }

        if (minecraftWanted) addMinecraft(atlas, density);

        if (upload(backend, atlas)) return;

        LOGGER.error("The fonts do not fit into a texture, so only Dear ImGui's default font is available");
        LOADED.clear();
        minecraft = null;
        atlas.clear();
        atlas.addFontDefault();
        upload(backend, atlas);
    }

    // Dear ImGui's default font at the same size is the base, for characters Minecraft's pictures do not cover. It and
    // the fallbacks are rasterized per framebuffer pixel, and the whole font is then scaled to Minecraft's text size
    private static void addMinecraft(ImFontAtlas atlas, float density) {
        // The pictures can only be copied into the single channel texture
        if (!canShowOpacity()) {
            LOGGER.warn("Minecraft's font needs texture swizzling, which this graphics card lacks");
            return;
        }

        GLYPHS.putAll(MinecraftGlyphs.read());
        int size = MinecraftImGuiFont.SIZE * builtScale;
        ImFontConfig config = new ImFontConfig();
        config.setSizePixels(size);
        config.setOversampleH(1);
        config.setOversampleV(1);
        config.setPixelSnapH(true);
        ImFont font = atlas.addFontDefault(config);
        config.destroy();
        addFallbacks(atlas, size, 1.0F);
        font.setScale(1.0F / density);
        // Wide enough that thousands of pictures do not make the texture taller than allowed
        atlas.setTexDesiredWidth(MINECRAFT_ATLAS_WIDTH);
        ImVec2 offset = new ImVec2();

        GLYPHS.forEach((codePoint, glyph) -> {
            offset.set(0.0F, (float) glyph.top() * builtScale);
            atlas.addCustomRectFontGlyph(font, (short) codePoint.intValue(), cells(glyph.width(), glyph),
                    cells(glyph.height(), glyph), glyph.advance() * builtScale, offset);
        });
        minecraft = font;
    }

    // The length in the texture of a length of a picture, at least one pixel as Dear ImGui requires
    private static int cells(int length, MinecraftGlyphs.Glyph glyph) {
        return Math.max(1, Math.round(length * glyph.scale() * builtScale));
    }

    // Enlarges every picture into the place Dear ImGui reserved for it
    private static void drawGlyphs(ImFont font, ByteBuffer pixels, int width, int height) {
        GLYPHS.forEach((codePoint, glyph) -> {
            if (glyph.width() == 0) return;

            ImFontGlyph place = font.findGlyph(codePoint);
            int left = Math.round(place.getU0() * width);
            int top = Math.round(place.getV0() * height);
            float step = glyph.scale() * builtScale;

            for (int y = 0; y < cells(glyph.height(), glyph); y++) {
                int row = Math.min(glyph.height() - 1, (int) ((y + 0.5F) / step));

                for (int x = 0; x < cells(glyph.width(), glyph); x++) {
                    int column = Math.min(glyph.width() - 1, (int) ((x + 0.5F) / step));
                    pixels.put((top + y) * width + left + x, glyph.opacity().get(row * glyph.width() + column));
                }
            }
        });
    }

    private static boolean glyphsChanged() {
        return minecraftWanted && !MinecraftGlyphs.read().equals(GLYPHS);
    }

    private static boolean canShowOpacity() {
        GLCapabilities capabilities = GL.getCapabilities();

        return capabilities.OpenGL33 || capabilities.GL_ARB_texture_swizzle;
    }

    private static void addFallbacks(ImFontAtlas atlas, float size, float density) {
        FALLBACKS.forEach((file, ranges) -> {
            byte[] data = FILES.get(file);

            if (data != null) add(atlas, data, size, density, true, ranges);
        });
    }

    private static ImFont add(ImFontAtlas atlas, byte[] data, float size, float density, boolean merged,
            short[] ranges) {
        ImFontConfig config = new ImFontConfig();
        config.setMergeMode(merged);
        config.setRasterizerDensity(density);
        // Oversampling helps small text on low resolution screens only, and doubles the room taken
        config.setOversampleH(density > 1.0F ? 1 : 2);
        ImFont font = atlas.addFontFromMemoryTTF(data, size, config, ranges);
        config.destroy();

        return font;
    }

    // False if the graphics card refused the texture
    private static boolean upload(ImGuiImplGl3 backend, ImFontAtlas atlas) {
        if (texture != 0) {
            GL11.glDeleteTextures(texture);
            texture = 0;
        }

        // Only errors of this upload are of interest
        GL11.glGetError();

        // The backend keeps the texture it made at the start, unused: without one, it would build its own again on the
        // next frame, replacing this one
        if (canShowOpacity()) {
            uploadOpacity(atlas);
        } else {
            backend.destroyFontsTexture();
            backend.createFontsTexture();
        }

        return GL11.glGetError() == GL11.GL_NO_ERROR;
    }

    private static void uploadOpacity(ImFontAtlas atlas) {
        ImInt width = new ImInt();
        ImInt height = new ImInt();
        ByteBuffer pixels = atlas.getTexDataAsAlpha8(width, height);

        if (minecraft != null) drawGlyphs(minecraft, pixels, width.get(), height.get());

        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
        int previousRowLength = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
        int previousSkippedPixels = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
        int previousSkippedRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);
        setUnpacking(1, 0, 0, 0);

        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexParameteriv(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_RGBA, ALPHA_AS_WHITE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, width.get(), height.get(), 0, GL11.GL_RED,
                GL11.GL_UNSIGNED_BYTE, pixels);

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        setUnpacking(previousAlignment, previousRowLength, previousSkippedPixels, previousSkippedRows);
        atlas.setTexID(texture);
        // The pixels are on the graphics card now
        atlas.clearTexData();
    }

    private static void setUnpacking(int alignment, int rowLength, int skippedPixels, int skippedRows) {
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, alignment);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, rowLength);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, skippedPixels);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, skippedRows);
    }

    private static boolean filesChanged() {
        Map<ResourceLocation, byte[]> current = readFiles();

        if (!current.keySet().equals(FILES.keySet())) return true;

        return current.entrySet().stream().anyMatch(file -> !Arrays.equals(file.getValue(), FILES.get(file.getKey())));
    }

    private static Map<ResourceLocation, byte[]> readFiles() {
        // Several sizes often share a file, which is read, and complained about, once
        Set<ResourceLocation> wanted = new LinkedHashSet<>(FALLBACKS.keySet());
        FONTS.forEach(font -> wanted.add(font.file()));

        Map<ResourceLocation, byte[]> files = new HashMap<>();
        wanted.forEach(file -> read(file).ifPresent(data -> files.put(file, data)));

        return files;
    }

    // Dear ImGui stops the game on data it cannot make sense of, so the file is checked first
    private static Optional<byte[]> read(ResourceLocation file) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);

        if (resource.isEmpty()) {
            LOGGER.warn("Missing font file {}", file);
            return Optional.empty();
        }

        try (InputStream stream = resource.get().open()) {
            byte[] data = stream.readAllBytes();

            if (isFont(data)) return Optional.of(data);

            LOGGER.warn("Not a TrueType or OpenType font: {}", file);
        } catch (IOException e) {
            LOGGER.warn("Failed to read the font {}", file, e);
        }

        return Optional.empty();
    }

    private static boolean isFont(byte[] data) {
        if (data.length < Integer.BYTES) return false;

        int signature = ByteBuffer.wrap(data).getInt();

        return Arrays.stream(SIGNATURES).anyMatch(known -> known == signature);
    }
}
