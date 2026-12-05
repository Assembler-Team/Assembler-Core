package com.macuguita.mod_assembler.impl.text.effect;

import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;
//? if >=1.21 {
import java.util.List;
import java.util.function.Function;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//?} else {
/*import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.macuguita.mod_assembler.api.text.ImGuiTextEffect;
import com.mojang.serialization.JsonOps;
import org.jspecify.annotations.Nullable;
*///?}

/**
 * Keeps the text effects of a style when it is saved or sent. Without the library on the other side, the field is
 * ignored.
 */
@ApiStatus.Internal
public final class StyleEffectSerialization {
    private StyleEffectSerialization() {}

    //? if >=1.21 {
    public static MapCodec<Style> addTo(MapCodec<Style> codec) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                codec.forGetter(Function.identity()),
                ImGuiTextEffectImpl.LIST_CODEC.optionalFieldOf(ImGuiTextEffectImpl.KEY, List.of())
                        .forGetter(StyleEffects::of)
        ).apply(instance, StyleEffects::with));
    }
    //?} else {
    /*// 1.20.1 reads and writes styles with Gson
    public static @Nullable Style read(@Nullable Style style, JsonElement json) {
        if (style == null || !json.isJsonObject()) return style;

        JsonElement effects = json.getAsJsonObject().get(ImGuiTextEffectImpl.KEY);

        if (effects == null) return style;

        var result = ImGuiTextEffectImpl.LIST_CODEC.parse(JsonOps.INSTANCE, effects);
        List<ImGuiTextEffect> list = result.result()
                .orElseThrow(() -> new JsonParseException(result.error().orElseThrow().message()));

        return StyleEffects.with(style, list);
    }

    public static @Nullable JsonElement write(@Nullable JsonElement json, Style style) {
        List<ImGuiTextEffect> effects = StyleEffects.of(style);

        if (effects.isEmpty() || !(json instanceof JsonObject object)) return json;

        ImGuiTextEffectImpl.LIST_CODEC.encodeStart(JsonOps.INSTANCE, effects).result()
                .ifPresent(value -> object.add(ImGuiTextEffectImpl.KEY, value));

        return json;
    }
    *///?}
}
