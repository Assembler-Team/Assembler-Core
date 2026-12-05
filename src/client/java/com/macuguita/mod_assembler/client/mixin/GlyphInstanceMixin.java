package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import com.macuguita.mod_assembler.client.impl.text.effect.StyleEffects;
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectVertices;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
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

// See-through and offset text, as on name tags and signs, keeps Minecraft's own look in those passes
@Mixin(targets = "net.minecraft.client.gui.font.glyphs.BakedSheetGlyph$GlyphInstance")
class GlyphInstanceMixin {
    @Shadow @Final private Style style;

    // Named with its types, as NeoForge adds another renderType that the game does not call
    @ModifyReturnValue(
            method = "renderType(Lnet/minecraft/client/gui/Font$DisplayMode;)Lnet/minecraft/client/renderer/rendertype/RenderType;",
            at = @At("RETURN"))
    private RenderType mod_assembler$effectType(RenderType type, Font.DisplayMode mode) {
        List<ImGuiTextEffect> effects = StyleEffects.of(style);

        if (effects.isEmpty() || mode != Font.DisplayMode.NORMAL) return type;

        return TextEffectPipelines.renderType(type, effects);
    }

    @ModifyReturnValue(method = "guiPipeline", at = @At("RETURN"))
    //? if >=26.4 {
    /^private GuiPipeline mod_assembler$effectPipeline(GuiPipeline pipeline) {
    ^///?} else {
    private RenderPipeline mod_assembler$effectPipeline(RenderPipeline pipeline) {
    //?}
        List<ImGuiTextEffect> effects = StyleEffects.of(style);

        return effects.isEmpty() ? pipeline : TextEffectPipelines.screenPipeline(pipeline, effects);
    }

    @WrapMethod(method = "render")
    private void mod_assembler$markVertices(Matrix4fc pose, VertexConsumer buffer, int light, boolean flat,
            Operation<Void> original) {
        TextEffectVertices.setMarking(!StyleEffects.of(style).isEmpty());

        try {
            original.call(pose, buffer, light, flat);
        } finally {
            TextEffectVertices.setMarking(false);
        }
    }
}
*///?}
