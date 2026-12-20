package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.client.impl.text.effect.TextEffectPipelines;
import com.macuguita.assembler_core.client.impl.text.effect.TextEffectVertices;
import com.macuguita.assembler_core.impl.text.effect.StyleEffects;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
//? if >=26.4 {
/^import net.minecraft.client.gui.GuiPipeline;
^///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}

@Mixin(targets = "net.minecraft.client.gui.font.glyphs.BakedSheetGlyph$GlyphInstance")
class GlyphInstanceMixin {
    @Shadow @Final private Style style;

    // Named with its types, as NeoForge adds another renderType that the game does not call
    @ModifyReturnValue(
            method = "renderType(Lnet/minecraft/client/gui/Font$DisplayMode;)Lnet/minecraft/client/renderer/rendertype/RenderType;",
            at = @At("RETURN"))
    private RenderType assembler_core$effectType(RenderType type) {
        List<TextEffect> effects = StyleEffects.of(style);

        // The type already is that of the mode, and every mode takes the effects, as name tags draw their text in two
        return effects.isEmpty() ? type : TextEffectPipelines.renderType(type, effects);
    }

    @ModifyReturnValue(method = "guiPipeline", at = @At("RETURN"))
    //? if >=26.4 {
    /^private GuiPipeline assembler_core$effectPipeline(GuiPipeline pipeline) {
    ^///?} else {
    private RenderPipeline assembler_core$effectPipeline(RenderPipeline pipeline) {
    //?}
        List<TextEffect> effects = StyleEffects.of(style);

        return effects.isEmpty() ? pipeline : TextEffectPipelines.screenPipeline(pipeline, effects);
    }

    @WrapMethod(method = "render")
    private void assembler_core$markVertices(Matrix4fc pose, VertexConsumer buffer, int light, boolean flat,
            Operation<Void> original) {
        if (StyleEffects.of(style).isEmpty()) {
            original.call(pose, buffer, light, flat);

            return;
        }

        TextEffectVertices.beginMarking();

        try {
            original.call(pose, buffer, light, flat);
        } finally {
            TextEffectVertices.endMarking();
        }
    }
}
*///?}
