package com.macuguita.assembler_core.client.impl.font;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.gpu.GpuBackend;
import com.macuguita.assembler_core.client.mixin.ClientLanguageAccessor;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.macuguita.imgui.ImFont;
import com.macuguita.imgui.ImFontAtlas;
import com.macuguita.imgui.ImFontConfig;
import com.macuguita.imgui.ImFontGlyph;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImVec2;
import com.macuguita.imgui.type.ImInt;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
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
 * <p>The default font is Noto Sans, with Heebo merged into it for Hebrew, and Noto Sans CJK. As there are tens of
 * thousands of Chinese, Japanese and Korean characters, only those of the game's language and those its translations
 * use are taken.
 *
 * <p>The texture only has to hold how opaque each pixel is, so it is uploaded with one byte per pixel instead of the
 * four Dear ImGui's backend would use, where the graphics card can present it as white. Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiFontAtlas {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Each takes room in the texture, so this many means sizes are being made up on the fly
    private static final int MAX_FONTS = 32;
    private static final float DEFAULT_FONT_SIZE = 16.0F;
    private static final ResourceLocation DEFAULT_FONT = builtIn("font/noto_sans.ttf");
    private static final ResourceLocation CJK_FONT = builtIn("font/noto_sans_cjk.otf");
    private static final ResourceLocation HEBREW_FONT = builtIn("font/heebo.ttf");
    // The Hebrew block and its presentation forms, few enough to take in every language
    private static final short[] HEBREW_CHARACTERS = {0x0590, 0x05FF, (short) 0xFB1D, (short) 0xFB4F, 0};
    // Cheap enough to take in every language: symbols, CJK punctuation, kana and full width forms
    private static final short[] CJK_COMMON = {0x2000, 0x2BFF, 0x3000, 0x31FF, (short) 0xFF00, (short) 0xFFEF, 0};
    // Wide enough that thousands of characters do not make the texture taller than allowed
    private static final int LARGE_ATLAS_WIDTH = 4096;
    // Every character Dear ImGui can hold, as pairs of first and last, ended by zero. Fonts skip those they lack.
    private static final short[] ALL_CHARACTERS = {0x20, (short) 0xFFFF, 0};
    // How TrueType and OpenType files and collections of them begin
    private static final int[] SIGNATURES = {0x00010000, 0x74727565, 0x4F54544F, 0x74746366};

    private static final Object STATE_LOCK = new Object();
    private static final Set<ImGuiFontImpl> FONTS = new LinkedHashSet<>();
    // Each fallback with the characters wanted from it, in the order they were added
    private static final Map<ResourceLocation, short[]> FALLBACKS = new LinkedHashMap<>();
    private static final Map<ImGuiFontImpl, ImFont> LOADED = new HashMap<>();
    // The contents the texture was built from; files that could not be used are left out
    private static final Map<ResourceLocation, byte[]> FILES = new HashMap<>();

    // The pictures Minecraft's font was built from
    private static final Map<Integer, MinecraftGlyphs.Glyph> GLYPHS = new LinkedHashMap<>();

    private static volatile boolean outdated = true;
    private static boolean reloaded;
    private static volatile boolean minecraftWanted;
    private static float builtDensity;
    private static int builtScale;
    // Minecraft's font, while it is loaded
    @Nullable
    private static ImFont minecraft;
    // The characters taken from the CJK font, which is only merged into the default font
    private static short[] cjkCharacters = CJK_COMMON;

    private enum FontMode {
        BASE,
        MERGED
    }

    private enum CjkMode {
        INCLUDED,
        OMITTED
    }

    private ImGuiFontAtlas() {}

    private static ResourceLocation builtIn(String path) {
        return ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, path);
    }

    public static void addFallback(ResourceLocation file) {
        add(file, ALL_CHARACTERS);
    }

    public static void addFallback(ResourceLocation file, short[] glyphRanges) {
        add(file, checkRanges(glyphRanges));
    }

    private static void add(ResourceLocation file, short[] ranges) {
        synchronized (STATE_LOCK) {
            if (FALLBACKS.putIfAbsent(file, ranges) == null) outdated = true;
        }
    }

    private static Map<ResourceLocation, short[]> snapshotFallbacks() {
        synchronized (STATE_LOCK) {
            return new LinkedHashMap<>(FALLBACKS);
        }
    }

    private static List<ImGuiFontImpl> snapshotFonts() {
        synchronized (STATE_LOCK) {
            return new ArrayList<>(FONTS);
        }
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

    static void preload(ImGuiFontImpl font) {
        synchronized (STATE_LOCK) {
            if (FONTS.contains(font)) return;

            if (FONTS.size() >= MAX_FONTS) {
                throw new IllegalStateException("More than " + MAX_FONTS + " fonts in use, adding " + font);
            }

            FONTS.add(font);
            outdated = true;
        }
    }

    static void preloadMinecraft() {
        if (!minecraftWanted) {
            minecraftWanted = true;
            outdated = true;
        }
    }

    static Optional<ImFont> get(ImGuiFontImpl font) {
        preload(font);

        return Optional.ofNullable(LOADED.get(font));
    }

    static Optional<ImFont> minecraft() {
        preloadMinecraft();

        return Optional.ofNullable(minecraft);
    }

    public static void markReloaded() {
        reloaded = true;
    }

    // Between frames, once the backends know the size of the framebuffer
    public static void update(GpuBackend gpu) {
        // Resources are not settled while they reload
        if (Minecraft.getInstance().getOverlay() != null) return;

        List<ImGuiFontImpl> fonts = snapshotFonts();
        Map<ResourceLocation, short[]> fallbacks = snapshotFallbacks();
        boolean includeMinecraft = minecraftWanted;

        if (reloaded) {
            reloaded = false;
            // A rebuild that is already due reads the files anyway
            if (!outdated) {
                outdated = filesChanged(fonts, fallbacks) || glyphsChanged(includeMinecraft) || cjkChanged();
            }
        }

        // Characters are rasterized at the resolution of the framebuffer
        float density = GuiScales.framebufferScale();

        // Minecraft's font is copied at a whole number of framebuffer pixels per GUI pixel, which keeps it sharp
        int scale = includeMinecraft ? Math.max(1, Math.round(GuiScales.guiPixel() * density)) : 0;

        if (!outdated && density == builtDensity && scale == builtScale) return;

        outdated = false;
        // Re-snapshot after clearing outdated so concurrent preload/addFallback calls are never missed
        fonts = snapshotFonts();
        fallbacks = snapshotFallbacks();
        includeMinecraft = minecraftWanted;
        scale = includeMinecraft ? Math.max(1, Math.round(GuiScales.guiPixel() * density)) : 0;
        builtDensity = density;
        builtScale = scale;
        build(gpu, density, fonts, fallbacks, includeMinecraft);
    }

    private static void build(GpuBackend gpu, float density, List<ImGuiFontImpl> fonts,
            Map<ResourceLocation, short[]> fallbacks, boolean includeMinecraft) {
        FILES.clear();
        FILES.putAll(readFiles(fonts, fallbacks));

        ImFontAtlas atlas = ImGui.getIO().getFonts();
        cjkCharacters = readCjkCharacters(atlas);

        if (fill(gpu, atlas, density, fonts, fallbacks, includeMinecraft, CjkMode.INCLUDED)) return;

        LOGGER.warn("The fonts do not fit into a texture, so Chinese, Japanese and Korean are left out");

        if (fill(gpu, atlas, density, fonts, fallbacks, includeMinecraft, CjkMode.OMITTED)) return;

        LOGGER.error("The fonts do not fit into a texture, so only Dear ImGui's default font is available");
        clear(atlas);
        atlas.addFontDefault();
        upload(gpu, atlas);
    }

    private static void clear(ImFontAtlas atlas) {
        LOADED.clear();
        minecraft = null;
        GLYPHS.clear();
        atlas.clear();
        atlas.setTexDesiredWidth(0);
    }

    // False if the graphics card refused the texture
    private static boolean fill(GpuBackend gpu, ImFontAtlas atlas, float density, List<ImGuiFontImpl> fonts,
            Map<ResourceLocation, short[]> fallbacks, boolean includeMinecraft, CjkMode cjkMode) {
        clear(atlas);
        // The first font is the one used when none is pushed
        addBase(atlas, DEFAULT_FONT_SIZE, density);
        addFallbacks(atlas, fallbacks, DEFAULT_FONT_SIZE, density);
        byte[] hebrew = FILES.get(HEBREW_FONT);

        if (hebrew != null) add(atlas, hebrew, DEFAULT_FONT_SIZE, density, FontMode.MERGED, HEBREW_CHARACTERS);

        byte[] cjk = FILES.get(CJK_FONT);

        // Four bytes per pixel would make this many characters too costly
        if (cjkMode == CjkMode.INCLUDED && cjk != null && gpu.supportsOpacityFonts()) {
            add(atlas, cjk, DEFAULT_FONT_SIZE, density, FontMode.MERGED, cjkCharacters);
            atlas.setTexDesiredWidth(LARGE_ATLAS_WIDTH);
        }

        for (ImGuiFontImpl font : fonts) {
            byte[] data = FILES.get(font.file());

            if (data == null) continue;

            LOADED.put(font, add(atlas, data, font.size(), density, FontMode.BASE, ALL_CHARACTERS));
            addFallbacks(atlas, fallbacks, font.size(), density);
        }

        if (includeMinecraft) addMinecraft(gpu, atlas, fallbacks, density);

        return upload(gpu, atlas);
    }

    // Noto Sans, or Dear ImGui's own font should a resource pack have broken it
    private static ImFont addBase(ImFontAtlas atlas, float size, float density) {
        byte[] data = FILES.get(DEFAULT_FONT);

        if (data != null) return add(atlas, data, size, density, FontMode.BASE, ALL_CHARACTERS);

        ImFontConfig config = new ImFontConfig();

        try {
            config.setSizePixels(size);
            config.setRasterizerDensity(density);
            return atlas.addFontDefault(config);
        } finally {
            config.destroy();
        }
    }

    // Noto Sans at the same size is the base, for characters Minecraft's pictures do not cover. It and the fallbacks
    // are rasterized per framebuffer pixel, and the whole font is then scaled to Minecraft's text size
    private static void addMinecraft(GpuBackend gpu, ImFontAtlas atlas, Map<ResourceLocation, short[]> fallbacks,
            float density) {
        // The pictures can only be copied into the single channel texture
        if (!gpu.supportsOpacityFonts()) {
            LOGGER.warn("Minecraft's font needs textures of opacity alone, which this graphics card cannot show");
            return;
        }

        GLYPHS.putAll(MinecraftGlyphs.read());
        int size = MinecraftImGuiFont.SIZE * builtScale;
        ImFont font = addBase(atlas, size, 1.0F);

        addFallbacks(atlas, fallbacks, size, 1.0F);
        font.setScale(1.0F / density);
        atlas.setTexDesiredWidth(LARGE_ATLAS_WIDTH);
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

            ImFontGlyph place = font.findGlyphNoFallback(codePoint);

            if (!place.isValidPtr()) return;

            int left = Math.round(place.getU0() * width);
            int top = Math.round(place.getV0() * height);
            int cellWidth = cells(glyph.width(), glyph);
            int cellHeight = cells(glyph.height(), glyph);

            if (left < 0 || top < 0 || left + cellWidth > width || top + cellHeight > height) return;

            float step = glyph.scale() * builtScale;

            for (int y = 0; y < cellHeight; y++) {
                int row = Math.min(glyph.height() - 1, (int) ((y + 0.5F) / step));

                for (int x = 0; x < cellWidth; x++) {
                    int column = Math.min(glyph.width() - 1, (int) ((x + 0.5F) / step));
                    pixels.put((top + y) * width + left + x, glyph.opacity().get(row * glyph.width() + column));
                }
            }
        });
    }

    private static boolean cjkChanged() {
        return !Arrays.equals(readCjkCharacters(ImGui.getIO().getFonts()), cjkCharacters);
    }

    // The characters of the game's language, and those its translations use, such as the names of languages
    private static short[] readCjkCharacters(ImFontAtlas atlas) {
        BitSet characters = new BitSet();
        addRanges(characters, CJK_COMMON);
        String language = Minecraft.getInstance().getLanguageManager().getSelected();

        if (language.startsWith("ja")) {
            addRanges(characters, atlas.getGlyphRangesJapanese());
        } else if (language.startsWith("zh") || language.equals("lzh")) {
            addRanges(characters, atlas.getGlyphRangesChineseFull());
        } else if (language.startsWith("ko")) {
            addRanges(characters, atlas.getGlyphRangesKorean());
        }

        if (Language.getInstance() instanceof ClientLanguage translations) {
            for (String value : ((ClientLanguageAccessor) translations).assembler_core$storage().values()) {
                value.chars().forEach(characters::set);
            }
        }

        // Zero ends the list, so it cannot be part of it
        characters.clear(0);

        return toRanges(characters);
    }

    private static void addRanges(BitSet characters, short[] ranges) {
        for (int i = 0; i + 1 < ranges.length && ranges[i] != 0; i += 2) {
            characters.set(Short.toUnsignedInt(ranges[i]), Short.toUnsignedInt(ranges[i + 1]) + 1);
        }
    }

    // Pairs of first and last character, ended by zero
    private static short[] toRanges(BitSet characters) {
        short[] ranges = new short[characters.cardinality() * 2 + 1];
        int length = 0;

        for (int first = characters.nextSetBit(0); first >= 0;) {
            int end = characters.nextClearBit(first);
            ranges[length++] = (short) first;
            ranges[length++] = (short) (end - 1);
            first = characters.nextSetBit(end);
        }

        // The rest is zero already
        return Arrays.copyOf(ranges, length + 1);
    }

    private static boolean glyphsChanged(boolean includeMinecraft) {
        return includeMinecraft && !MinecraftGlyphs.read().equals(GLYPHS);
    }

    private static void addFallbacks(ImFontAtlas atlas, Map<ResourceLocation, short[]> fallbacks, float size,
            float density) {
        fallbacks.forEach((file, ranges) -> {
            byte[] data = FILES.get(file);

            if (data != null) add(atlas, data, size, density, FontMode.MERGED, ranges);
        });
    }

    private static ImFont add(ImFontAtlas atlas, byte[] data, float size, float density, FontMode mode,
            short[] ranges) {
        ImFontConfig config = new ImFontConfig();

        try {
            config.setMergeMode(mode == FontMode.MERGED);
            config.setRasterizerDensity(density);
            // Oversampling helps small text on low resolution screens only, and doubles the room taken
            config.setOversampleH(density > 1.0F || size >= 18.0F ? 1 : 2);
            return atlas.addFontFromMemoryTTF(data, size, config, ranges);
        } finally {
            config.destroy();
        }
    }

    // False if the graphics card refused the texture
    private static boolean upload(GpuBackend gpu, ImFontAtlas atlas) {
        if (!gpu.supportsOpacityFonts()) return gpu.uploadColorFonts(atlas);

        ImInt width = new ImInt();
        ImInt height = new ImInt();
        ByteBuffer pixels = atlas.getTexDataAsAlpha8(width, height);

        if (minecraft != null) drawGlyphs(minecraft, pixels, width.get(), height.get());

        return gpu.uploadOpacityFonts(atlas, pixels, width.get(), height.get());
    }

    private static boolean filesChanged(List<ImGuiFontImpl> fonts, Map<ResourceLocation, short[]> fallbacks) {
        Map<ResourceLocation, byte[]> current = readFiles(fonts, fallbacks);

        if (!current.keySet().equals(FILES.keySet())) return true;

        return current.entrySet().stream().anyMatch(file -> !Arrays.equals(file.getValue(), FILES.get(file.getKey())));
    }

    private static Map<ResourceLocation, byte[]> readFiles(List<ImGuiFontImpl> fonts,
            Map<ResourceLocation, short[]> fallbacks) {
        // Several sizes often share a file, which is read, and complained about, once
        Set<ResourceLocation> wanted = new LinkedHashSet<>(fallbacks.keySet());
        wanted.add(DEFAULT_FONT);
        wanted.add(HEBREW_FONT);
        wanted.add(CJK_FONT);
        fonts.forEach(font -> wanted.add(font.file()));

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
