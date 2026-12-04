package com.macuguita.mod_assembler.client.mixin;

//? if <26.1 {
import java.util.List;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import com.macuguita.mod_assembler.client.impl.text.effect.StyleEffects;
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectShaders;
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

    @WrapOperation(
            method = "accept",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;renderType(Lnet/minecraft/client/gui/Font$DisplayMode;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType mod_assembler$applyEffects(BakedGlyph glyph, Font.DisplayMode mode,
            Operation<RenderType> original, @Local(argsOnly = true) Style style) {
        RenderType type = original.call(glyph, mode);
        List<ImGuiTextEffect> effects = StyleEffects.of(style);

        return effects.isEmpty() ? type : TextEffectShaders.renderType(type, effects, dropShadow, pose);
    }
}
//?}
