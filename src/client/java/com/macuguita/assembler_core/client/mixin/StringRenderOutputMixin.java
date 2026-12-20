package com.macuguita.assembler_core.client.mixin;

//? if <26.1 {
import java.util.List;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.client.impl.text.effect.TextEffectShaders;
import com.macuguita.assembler_core.impl.text.effect.StyleEffects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
class StringRenderOutputMixin {
    @Shadow @Final private boolean dropShadow;
    @Shadow @Final private Matrix4f pose;

    @Definition(
            id = "renderType",
            method = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;renderType(Lnet/minecraft/client/gui/Font$DisplayMode;)Lnet/minecraft/client/renderer/RenderType;")
    @Expression("?.renderType(?)")
    @WrapOperation(method = "accept", at = @At("MIXINEXTRAS:EXPRESSION"))
    private RenderType assembler_core$applyEffects(BakedGlyph glyph, Font.DisplayMode mode,
            Operation<RenderType> original, @Local(argsOnly = true) Style style) {
        RenderType type = original.call(glyph, mode);
        List<TextEffect> effects = StyleEffects.of(style);
        TextEffectShaders.Pass pass = dropShadow ? TextEffectShaders.Pass.SHADOW : TextEffectShaders.Pass.GLYPH;

        return effects.isEmpty() ? type : TextEffectShaders.renderType(type, effects, pass, pose);
    }
}
//?}
