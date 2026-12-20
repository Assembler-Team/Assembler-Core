package com.macuguita.assembler_core.impl.text.effect;

import java.util.List;

import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;
//? if >=1.21 {
import java.util.function.Function;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//?} else {
/*import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.macuguita.assembler_core.api.text.TextEffect;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import org.slf4j.Logger;
*///?}

/**
 * Keeps the text effects of a style when it is saved or sent. Without the library on the other side, the field is
 * ignored.
 */
@ApiStatus.Internal
public final class StyleEffectSerialization {
    //? if <1.21
    //private static final Logger LOGGER = LogUtils.getLogger();

    private StyleEffectSerialization() {}

    //? if >=1.21 {
    public static MapCodec<Style> addTo(MapCodec<Style> codec) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                codec.forGetter(Function.identity()),
                TextEffectImpl.LIST_CODEC.optionalFieldOf(TextEffectImpl.KEY, List.of())
                        .forGetter(StyleEffects::of)
        ).apply(instance, StyleEffects::with));
    }
    //?} else {
    /*// 1.20.1 reads and writes styles with Gson
    public static Style read(Style style, JsonElement json) {
        if (!json.isJsonObject()) return style;

        JsonElement effects = json.getAsJsonObject().get(TextEffectImpl.KEY);

        if (effects == null) return style;

        var result = TextEffectImpl.LIST_CODEC.parse(JsonOps.INSTANCE, effects);
        List<TextEffect> list = result.result()
                .orElseThrow(() -> new JsonParseException(result.error().orElseThrow().message()));

        return StyleEffects.with(style, list);
    }

    public static void write(JsonObject object, Style style) {
        List<TextEffect> effects = StyleEffects.of(style);

        if (effects.isEmpty()) return;

        TextEffectImpl.LIST_CODEC.encodeStart(JsonOps.INSTANCE, effects)
                .resultOrPartial(error -> LOGGER.warn("Failed to serialize text effects {}: {}", effects, error))
                .ifPresent(value -> object.add(TextEffectImpl.KEY, value));
    }
    *///?}
}
