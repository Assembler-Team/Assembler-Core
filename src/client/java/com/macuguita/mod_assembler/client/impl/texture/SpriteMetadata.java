package com.macuguita.mod_assembler.client.impl.texture;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.macuguita.mod_assembler.impl.ModAssemblerConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.datafixers.util.Either;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.ApiStatus;
import org.slf4j.Logger;

/**
 * Reads and caches optional {@code mod_assembler} metadata from {@code .mcmeta} files, and {@code gui} scaling plus
 * natural dimensions for arbitrary textures outside Minecraft's GUI sprite atlas. Cleared on resource reloads.
 */
@ApiStatus.Internal
public final class SpriteMetadata {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int FALLBACK_SIZE = 16;
    // Standard 8-byte PNG signature followed by a 13-byte IHDR chunk whose payload starts with width and height
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final int PNG_HEADER_BYTES = 24;
    private static final int PNG_IHDR_TYPE = 'I' << 24 | 'H' << 16 | 'D' << 8 | 'R';

    private static final Map<ResourceLocation, Extras> SPRITE_EXTRAS = new HashMap<>();
    private static final Map<ResourceLocation, TextureInfo> TEXTURES = new HashMap<>();
    private static final Map<ResourceLocation, Size> SIZES = new HashMap<>();

    private SpriteMetadata() {}

    /**
     * Outer padding in sprite pixels: the drawn sprite extends past the requested area by these amounts so protrusions
     * such as notches or bumps do not shrink the content area.
     */
    public record Padding(int left, int top, int right, int bottom) {
        public static final Padding ZERO = new Padding(0, 0, 0, 0);

        private static final Codec<Integer> NON_NEGATIVE = Codec.INT.xmap(value -> Math.max(0, value),
                Function.identity());
        private static final Codec<Padding> OBJECT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                NON_NEGATIVE.optionalFieldOf("left", 0).forGetter(Padding::left),
                NON_NEGATIVE.optionalFieldOf("top", 0).forGetter(Padding::top),
                NON_NEGATIVE.optionalFieldOf("right", 0).forGetter(Padding::right),
                NON_NEGATIVE.optionalFieldOf("bottom", 0).forGetter(Padding::bottom)
        ).apply(instance, Padding::new));
        private static final Codec<Padding> UNIFORM_CODEC = NON_NEGATIVE.xmap(
                all -> new Padding(all, all, all, all), Padding::left);
        public static final Codec<Padding> CODEC = Codec.either(UNIFORM_CODEC, OBJECT_CODEC).xmap(
                either -> either.map(Function.identity(), Function.identity()),
                padding -> padding.left == padding.top && padding.top == padding.right
                        && padding.right == padding.bottom ? Either.left(padding) : Either.right(padding));
    }

    /**
     * A fixed top-left sub-region (such as a portrait frame) that keeps its original size when a nine-sliced texture is
     * drawn taller than its source height.
     */
    public record Fixed(int width, int height) {
        public static final Fixed NONE = new Fixed(0, 0);

        private static final Codec<Integer> NON_NEGATIVE = Codec.INT.xmap(value -> Math.max(0, value),
                Function.identity());
        public static final Codec<Fixed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                NON_NEGATIVE.optionalFieldOf("width", 0).forGetter(Fixed::width),
                NON_NEGATIVE.optionalFieldOf("height", 0).forGetter(Fixed::height)
        ).apply(instance, Fixed::new));
    }

    /**
     * Mod Assembler's optional {@code .mcmeta} section.
     */
    public record Extras(Padding padding, Fixed fixed) {
        public static final Extras EMPTY = new Extras(Padding.ZERO, Fixed.NONE);
        public static final Codec<Extras> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Padding.CODEC.optionalFieldOf("padding", Padding.ZERO).forGetter(Extras::padding),
                Fixed.CODEC.optionalFieldOf("fixed", Fixed.NONE).forGetter(Extras::fixed)
        ).apply(instance, Extras::new));
    }

    public record Size(int width, int height) {}

    public record TextureInfo(GuiSpriteScaling scaling, Extras extras, int width, int height) {}

    private record MetaFile(GuiMetadataSection gui, Extras extras) {
        private static final Codec<MetaFile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GuiMetadataSection.CODEC.optionalFieldOf("gui", GuiMetadataSection.DEFAULT).forGetter(MetaFile::gui),
                Extras.CODEC.optionalFieldOf(ModAssemblerConstants.MOD_ID, Extras.EMPTY).forGetter(MetaFile::extras)
        ).apply(instance, MetaFile::new));
    }

    private record ExtrasOnly(Extras extras) {
        private static final Codec<ExtrasOnly> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Extras.CODEC.optionalFieldOf(ModAssemblerConstants.MOD_ID, Extras.EMPTY).forGetter(ExtrasOnly::extras)
        ).apply(instance, ExtrasOnly::new));
    }

    public static void clear() {
        SPRITE_EXTRAS.clear();
        TEXTURES.clear();
        SIZES.clear();
    }

    public static Extras extrasForSprite(ResourceLocation spriteId) {
        return SPRITE_EXTRAS.computeIfAbsent(spriteId, id -> {
            ResourceLocation file = id.withPath(path -> "textures/gui/sprites/" + path + ".png.mcmeta");

            return readExtras(file);
        });
    }

    public static Size sizeForSpriteFile(ResourceLocation spriteId) {
        return SIZES.computeIfAbsent(spriteId, id -> readSize(id.withPath(path -> "textures/gui/sprites/" + path
                + ".png")));
    }

    public static TextureInfo forTexture(ResourceLocation texture) {
        return TEXTURES.computeIfAbsent(texture, SpriteMetadata::loadTextureInfo);
    }

    private static TextureInfo loadTextureInfo(ResourceLocation texture) {
        ResourceLocation metaLocation = texture.withPath(path -> path + ".mcmeta");
        Optional<MetaFile> parsed = readJson(metaLocation, MetaFile.CODEC);
        GuiSpriteScaling scaling = parsed.map(meta -> meta.gui().scaling()).orElse(GuiSpriteScaling.DEFAULT);
        Extras extras = parsed.map(MetaFile::extras).orElse(Extras.EMPTY);

        if (scaling instanceof GuiSpriteScaling.NineSlice nineSlice) {
            return new TextureInfo(scaling, extras, nineSlice.width(), nineSlice.height());
        }

        if (scaling instanceof GuiSpriteScaling.Tile tile) {
            return new TextureInfo(scaling, extras, tile.width(), tile.height());
        }

        Size size = readSize(texture);

        return new TextureInfo(scaling, extras, size.width(), size.height());
    }

    private static Extras readExtras(ResourceLocation metaLocation) {
        return readJson(metaLocation, ExtrasOnly.CODEC).map(ExtrasOnly::extras).orElse(Extras.EMPTY);
    }

    private static <T> Optional<T> readJson(ResourceLocation location, Codec<T> codec) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        Optional<Resource> resource = resources.getResource(location);

        if (resource.isEmpty()) return Optional.empty();

        try (Reader reader = resource.get().openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);

            return codec.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> LOGGER.warn("Ignoring bad metadata in {}: {}", location, error));
        } catch (Exception e) {
            LOGGER.warn("Failed reading metadata of: {}", location, e);
            return Optional.empty();
        }
    }

    private static Size readSize(ResourceLocation texture) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        Optional<Resource> resource = resources.getResource(texture);

        if (resource.isEmpty()) return new Size(FALLBACK_SIZE, FALLBACK_SIZE);

        try {
            Optional<Size> pngSize = readPngHeaderSize(resource.get());

            if (pngSize.isPresent()) return pngSize.get();

            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                return new Size(image.getWidth(), image.getHeight());
            }
        } catch (Exception e) {
            LOGGER.warn("Failed reading dimensions of: {}", texture, e);
            return new Size(FALLBACK_SIZE, FALLBACK_SIZE);
        }
    }

    // Reads width and height straight from a PNG's IHDR chunk so opening a sprite never decompresses its pixels
    private static Optional<Size> readPngHeaderSize(Resource resource) throws IOException {
        try (InputStream in = resource.open()) {
            byte[] header = in.readNBytes(PNG_HEADER_BYTES);

            if (header.length < PNG_HEADER_BYTES) return Optional.empty();
            if (!Arrays.equals(header, 0, PNG_SIGNATURE.length, PNG_SIGNATURE, 0, PNG_SIGNATURE.length)) {
                return Optional.empty();
            }

            ByteBuffer buffer = ByteBuffer.wrap(header, 12, 12);

            if (buffer.getInt() != PNG_IHDR_TYPE) return Optional.empty();

            int width = buffer.getInt();
            int height = buffer.getInt();

            if (width <= 0 || height <= 0) return Optional.empty();

            return Optional.of(new Size(width, height));
        }
    }

    public static int scalingWidth(GuiSpriteScaling scaling, int fallback) {
        if (scaling instanceof GuiSpriteScaling.NineSlice nineSlice) return nineSlice.width();
        if (scaling instanceof GuiSpriteScaling.Tile tile) return tile.width();

        return fallback;
    }

    public static int scalingHeight(GuiSpriteScaling scaling, int fallback) {
        if (scaling instanceof GuiSpriteScaling.NineSlice nineSlice) return nineSlice.height();
        if (scaling instanceof GuiSpriteScaling.Tile tile) return tile.height();

        return fallback;
    }
}
