package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectVertices;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// A glyph and its shadow are drawn together, so their vertices are told apart here. The calls draw the shadow, the bold
// shadow, the glyph and the bold glyph, in this order
@Mixin(BakedSheetGlyph.class)
class BakedSheetGlyphMixin {
    private static final String RENDER_CHAR = "renderChar";
    private static final String RENDER =
            "Lnet/minecraft/client/gui/font/glyphs/BakedSheetGlyph;render(ZFFFLorg/joml/Matrix4fc;Lcom/mojang/blaze3d/vertex/VertexConsumer;IZI)V";
    private static final String SET_LIGHT =
            "Lcom/mojang/blaze3d/vertex/VertexConsumer;setLight(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;";

    @WrapOperation(method = RENDER_CHAR, at = @At(value = "INVOKE", target = RENDER, ordinal = 0))
    private void mod_assembler$shadow(BakedSheetGlyph glyph, boolean italic, float x, float y, float z, Matrix4fc pose,
            VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold, TextEffectVertices.light(light, x - 1.0F, pose, true));
    }

    @WrapOperation(method = RENDER_CHAR, at = @At(value = "INVOKE", target = RENDER, ordinal = 1))
    private void mod_assembler$boldShadow(BakedSheetGlyph glyph, boolean italic, float x, float y, float z,
            Matrix4fc pose, VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold, TextEffectVertices.light(light, x - 2.0F, pose, true));
    }

    @WrapOperation(method = RENDER_CHAR, at = @At(value = "INVOKE", target = RENDER, ordinal = 2))
    private void mod_assembler$glyph(BakedSheetGlyph glyph, boolean italic, float x, float y, float z, Matrix4fc pose,
            VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold, TextEffectVertices.light(light, x, pose, false));
    }

    @WrapOperation(method = RENDER_CHAR, at = @At(value = "INVOKE", target = RENDER, ordinal = 3))
    private void mod_assembler$boldGlyph(BakedSheetGlyph glyph, boolean italic, float x, float y, float z,
            Matrix4fc pose, VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold, TextEffectVertices.light(light, x - 1.0F, pose, false));
    }

    // The vertices of a glyph are written in this order
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = SET_LIGHT, ordinal = 0))
    private int mod_assembler$topLeft(int light) {
        return TextEffectVertices.corner(light, 0);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = SET_LIGHT, ordinal = 1))
    private int mod_assembler$bottomLeft(int light) {
        return TextEffectVertices.corner(light, 1);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = SET_LIGHT, ordinal = 2))
    private int mod_assembler$bottomRight(int light) {
        return TextEffectVertices.corner(light, 2);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = SET_LIGHT, ordinal = 3))
    private int mod_assembler$topRight(int light) {
        return TextEffectVertices.corner(light, 3);
    }
}
*///?}
