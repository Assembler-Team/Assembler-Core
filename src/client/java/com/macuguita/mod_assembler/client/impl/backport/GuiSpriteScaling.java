package com.macuguita.mod_assembler.client.impl.backport;

//? if <1.21 {
/*import java.util.OptionalInt;
import java.util.function.Function;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus;

// Backport of vanilla's net.minecraft.client.resources.metadata.gui.GuiSpriteScaling, written for the older codecs
@ApiStatus.Internal
public interface GuiSpriteScaling {
    Codec<GuiSpriteScaling> CODEC = Type.CODEC.dispatch(GuiSpriteScaling::type, Type::codec);
    GuiSpriteScaling DEFAULT = new Stretch();

    Type type();

    record NineSlice(int width, int height, Border border, boolean stretchInner) implements GuiSpriteScaling {
        public static final Codec<NineSlice> CODEC = RecordCodecBuilder.<NineSlice>mapCodec(instance -> instance.group(
                        ExtraCodecs.POSITIVE_INT.fieldOf("width").forGetter(NineSlice::width),
                        ExtraCodecs.POSITIVE_INT.fieldOf("height").forGetter(NineSlice::height),
                        Border.CODEC.fieldOf("border").forGetter(NineSlice::border),
                        Codec.BOOL.optionalFieldOf("stretch_inner", false).forGetter(NineSlice::stretchInner)
                ).apply(instance, NineSlice::new))
                .flatXmap(NineSlice::validate, NineSlice::validate)
                .codec();

        private static DataResult<NineSlice> validate(NineSlice nineSlice) {
            Border border = nineSlice.border();

            if (border.left() + border.right() >= nineSlice.width()) {
                return DataResult.error(() -> "Nine-sliced texture has no horizontal center slice: "
                        + border.left() + " + " + border.right() + " >= " + nineSlice.width());
            }

            if (border.top() + border.bottom() >= nineSlice.height()) {
                return DataResult.error(() -> "Nine-sliced texture has no vertical center slice: "
                        + border.top() + " + " + border.bottom() + " >= " + nineSlice.height());
            }

            return DataResult.success(nineSlice);
        }

        @Override
        public Type type() {
            return Type.NINE_SLICE;
        }

        public record Border(int left, int top, int right, int bottom) {
            private static final Codec<Border> VALUE_CODEC = ExtraCodecs.POSITIVE_INT.flatComapMap(
                    size -> new Border(size, size, size, size),
                    border -> {
                        OptionalInt size = border.unpackValue();

                        return size.isPresent()
                                ? DataResult.success(size.getAsInt())
                                : DataResult.error(() -> "Border has different side sizes");
                    });
            private static final Codec<Border> RECORD_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("left").forGetter(Border::left),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("top").forGetter(Border::top),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("right").forGetter(Border::right),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("bottom").forGetter(Border::bottom)
            ).apply(instance, Border::new));
            static final Codec<Border> CODEC = Codec.either(VALUE_CODEC, RECORD_CODEC).xmap(
                    either -> either.map(Function.identity(), Function.identity()),
                    border -> border.unpackValue().isPresent() ? Either.left(border) : Either.right(border));

            private OptionalInt unpackValue() {
                return left == top && top == right && right == bottom ? OptionalInt.of(left) : OptionalInt.empty();
            }
        }
    }

    record Stretch() implements GuiSpriteScaling {
        public static final Codec<Stretch> CODEC = Codec.unit(Stretch::new);

        @Override
        public Type type() {
            return Type.STRETCH;
        }
    }

    record Tile(int width, int height) implements GuiSpriteScaling {
        public static final Codec<Tile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("width").forGetter(Tile::width),
                ExtraCodecs.POSITIVE_INT.fieldOf("height").forGetter(Tile::height)
        ).apply(instance, Tile::new));

        @Override
        public Type type() {
            return Type.TILE;
        }
    }

    enum Type implements StringRepresentable {
        STRETCH("stretch", Stretch.CODEC),
        TILE("tile", Tile.CODEC),
        NINE_SLICE("nine_slice", NineSlice.CODEC);

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String key;
        private final Codec<? extends GuiSpriteScaling> codec;

        Type(String key, Codec<? extends GuiSpriteScaling> codec) {
            this.key = key;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return key;
        }

        public Codec<? extends GuiSpriteScaling> codec() {
            return codec;
        }
    }
}
*///?}
