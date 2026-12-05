package com.macuguita.mod_assembler.mixin;

import com.macuguita.mod_assembler.impl.text.effect.StyleEffectSerialization;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21 {
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
//?} else {
/*import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.jspecify.annotations.Nullable;
*///?}

@Mixin(Style.Serializer.class)
class StyleSerializerMixin {
    //? if >=1.21 {
    // Every codec of styles and components is made from this one
    @Definition(id = "mapCodec", method = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;", remap = false)
    @Expression("mapCodec(?)")
    @ModifyExpressionValue(method = "<clinit>", at = @At("MIXINEXTRAS:EXPRESSION"))
    private static MapCodec<Style> mod_assembler$saveEffects(MapCodec<Style> codec) {
        return StyleEffectSerialization.addTo(codec);
    }
    //?} else {
    /*@ModifyReturnValue(
            method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/network/chat/Style;",
            at = @At("RETURN"))
    private @Nullable Style mod_assembler$readEffects(@Nullable Style style, @Local(argsOnly = true) JsonElement json) {
        return style == null ? null : StyleEffectSerialization.read(style, json);
    }

    @ModifyReturnValue(
            method = "serialize(Lnet/minecraft/network/chat/Style;Ljava/lang/reflect/Type;Lcom/google/gson/JsonSerializationContext;)Lcom/google/gson/JsonElement;",
            at = @At("RETURN"))
    private @Nullable JsonElement mod_assembler$writeEffects(@Nullable JsonElement json,
            @Local(argsOnly = true) Style style) {
        if (json instanceof JsonObject object) StyleEffectSerialization.write(object, style);

        return json;
    }
    *///?}
}
