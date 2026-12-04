package com.macuguita.mod_assembler.client.impl.font;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.ApiStatus;
import org.slf4j.Logger;

/**
 * Reads the pictures of the characters of Minecraft's default font, for Dear ImGui to use.
 *
 * <p>Only the bitmap and space providers of the font can be read this way, which hold Latin, Greek, Cyrillic and a
 * number of symbols:
 * <pre>
 * for each pack's definition of the font, the pack with the highest priority first:
 *     for each of its providers, in order:
 *         a reference leads to another font, read the same way
 *         a bitmap is a grid of characters, a space lists how far characters move the text along
 *         characters already known keep their first picture
 * </pre>
 */
@ApiStatus.Internal
final class MinecraftGlyphs {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation DEFAULT_FONT =
            Objects.requireNonNull(ResourceLocation.tryBuild("minecraft", "default"));
    private static final int DEFAULT_HEIGHT = 8;
    // How far below the top of a line its baseline is, in GUI pixels
    private static final int BASELINE = 7;

    private MinecraftGlyphs() {}

    /**
     * The picture of a character.
     *
     * @param width the width of the picture in its own pixels, 0 for a space
     * @param height the height of the picture in its own pixels
     * @param scale how many GUI pixels one of its pixels covers
     * @param top how far below the top of the line the picture begins, in GUI pixels
     * @param advance how far the character moves the text along, in GUI pixels
     * @param opacity one byte per pixel, row by row
     */
    record Glyph(int width, int height, float scale, int top, float advance, ByteBuffer opacity) {}

    private record Provider(String type, Optional<ResourceLocation> file, Optional<ResourceLocation> id, int height,
            Optional<Integer> ascent, Optional<List<String>> chars, Optional<Map<String, Float>> advances) {
        private static final Codec<Provider> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("type").forGetter(Provider::type),
                ResourceLocation.CODEC.optionalFieldOf("file").forGetter(Provider::file),
                ResourceLocation.CODEC.optionalFieldOf("id").forGetter(Provider::id),
                Codec.INT.optionalFieldOf("height", DEFAULT_HEIGHT).forGetter(Provider::height),
                Codec.INT.optionalFieldOf("ascent").forGetter(Provider::ascent),
                Codec.STRING.listOf().optionalFieldOf("chars").forGetter(Provider::chars),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("advances").forGetter(Provider::advances)
        ).apply(instance, Provider::new));
        private static final Codec<List<Provider>> FILE_CODEC = CODEC.listOf().fieldOf("providers").codec();
    }

    /**
     * Reads the characters of the default font as the resource packs in use define them.
     *
     * @return the pictures by code point, only of characters Dear ImGui can hold
     */
    static Map<Integer, Glyph> read() {
        Map<Integer, Glyph> glyphs = new LinkedHashMap<>();
        readFont(DEFAULT_FONT, glyphs, new HashSet<>());

        return glyphs;
    }

    private static void readFont(ResourceLocation font, Map<Integer, Glyph> glyphs, Set<ResourceLocation> visited) {
        if (!visited.add(font)) return;

        ResourceLocation file = located("font/", font, ".json");
        List<Resource> definitions = Minecraft.getInstance().getResourceManager().getResourceStack(file);

        for (int i = definitions.size() - 1; i >= 0; i--) {
            for (Provider provider : providers(file, definitions.get(i))) {
                switch (provider.type()) {
                    case "reference" -> provider.id().ifPresent(id -> readFont(id, glyphs, visited));
                    case "bitmap" -> readBitmap(provider, glyphs);
                    case "space" -> readSpaces(provider, glyphs);
                    default -> {
                        // Other providers hold no pictures that can be read here
                    }
                }
            }
        }
    }

    private static ResourceLocation located(String directory, ResourceLocation id, String suffix) {
        return Objects.requireNonNull(
                ResourceLocation.tryBuild(id.getNamespace(), directory + id.getPath() + suffix));
    }

    private static List<Provider> providers(ResourceLocation file, Resource definition) {
        try (Reader reader = definition.openAsReader()) {
            return Provider.FILE_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .resultOrPartial(error -> LOGGER.warn("Bad font definition {}: {}", file, error))
                    .orElseGet(List::of);
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Failed to read the font definition {}", file, e);

            return List.of();
        }
    }

    private static void readSpaces(Provider provider, Map<Integer, Glyph> glyphs) {
        provider.advances().ifPresent(advances -> advances.forEach((character, advance) -> {
            if (character.isEmpty()) return;

            put(glyphs, character.codePointAt(0), new Glyph(0, 0, 1.0F, 0, advance, ByteBuffer.allocate(0)));
        }));
    }

    private static void readBitmap(Provider provider, Map<Integer, Glyph> glyphs) {
        if (provider.file().isEmpty() || provider.chars().isEmpty() || provider.ascent().isEmpty()) return;

        List<int[]> rows = provider.chars().get().stream().map(row -> row.codePoints().toArray()).toList();

        if (rows.isEmpty() || rows.get(0).length == 0 || provider.height() <= 0) return;

        ResourceLocation file = located("textures/", provider.file().get(), "");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);

        if (resource.isEmpty()) {
            LOGGER.warn("Missing font picture {}", file);
            return;
        }

        try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
            int cellWidth = image.getWidth() / rows.get(0).length;
            int cellHeight = image.getHeight() / rows.size();

            if (cellWidth <= 0 || cellHeight <= 0) return;

            float scale = (float) provider.height() / cellHeight;
            int top = BASELINE - provider.ascent().get();

            for (int row = 0; row < rows.size(); row++) {
                int[] characters = rows.get(row);

                for (int column = 0; column < Math.min(characters.length, rows.get(0).length); column++) {
                    // Zero marks an empty cell
                    if (characters[column] == 0 || glyphs.containsKey(characters[column])) continue;

                    put(glyphs, characters[column],
                            cut(image, column * cellWidth, row * cellHeight, cellWidth, cellHeight, scale, top));
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to read the font picture {}", file, e);
        }
    }

    // A character is as wide as what is drawn in its cell, and leaves a GUI pixel after it, as in Minecraft
    private static Glyph cut(NativeImage image, int left, int upper, int cellWidth, int cellHeight, float scale,
            int top) {
        int width = cellWidth;

        while (width > 0 && isColumnEmpty(image, left + width - 1, upper, cellHeight)) {
            width--;
        }

        ByteBuffer opacity = ByteBuffer.allocate(width * cellHeight);

        for (int y = 0; y < cellHeight; y++) {
            for (int x = 0; x < width; x++) {
                opacity.put(y * width + x, opacity(image, left + x, upper + y));
            }
        }

        float advance = (int) (0.5F + width * scale) + 1;

        return new Glyph(width, cellHeight, scale, top, advance, opacity);
    }

    private static boolean isColumnEmpty(NativeImage image, int x, int upper, int height) {
        for (int y = upper; y < upper + height; y++) {
            if (opacity(image, x, y) != 0) return false;
        }

        return true;
    }

    // Opacity is in the highest byte, whichever order the colors are in
    private static byte opacity(NativeImage image, int x, int y) {
        //? if >=1.21.2 {
        /*return (byte) (image.getPixel(x, y) >>> 24);
        *///?} else {
        return (byte) (image.getPixelRGBA(x, y) >>> 24);
        //?}
    }

    private static void put(Map<Integer, Glyph> glyphs, int codePoint, Glyph glyph) {
        // Dear ImGui's characters are 16 bits
        if (codePoint <= Character.MAX_VALUE && !Character.isSurrogate((char) codePoint)) {
            glyphs.putIfAbsent(codePoint, glyph);
        }
    }
}
