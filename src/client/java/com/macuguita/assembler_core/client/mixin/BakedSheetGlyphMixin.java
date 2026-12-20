package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.macuguita.assembler_core.client.impl.text.effect.TextEffectVertices;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// A glyph and its shadow are drawn together, so their vertices are told apart here. The calls draw the shadow, the bold
// shadow, the glyph and the bold glyph, in this order
@Mixin(BakedSheetGlyph.class)
class BakedSheetGlyphMixin {
    @Unique
    private static final String assembler_core$RENDER_CHAR = "renderChar";
    @Unique
    private static final String assembler_core$RENDER =
            "Lnet/minecraft/client/gui/font/glyphs/BakedSheetGlyph;render(ZFFFLorg/joml/Matrix4fc;Lcom/mojang/blaze3d/vertex/VertexConsumer;IZI)V";
    @Unique
    private static final String assembler_core$SET_LIGHT =
            "Lcom/mojang/blaze3d/vertex/VertexConsumer;setLight(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;";

    @WrapOperation(method = assembler_core$RENDER_CHAR, at = @At(value = "INVOKE", target = assembler_core$RENDER, ordinal = 0))
    private void assembler_core$shadow(BakedSheetGlyph glyph, boolean italic, float x, float y, float z, Matrix4fc pose,
            VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original,
            @Local(ordinal = 0) float baseX) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold,
                TextEffectVertices.light(light, baseX, pose, TextEffectVertices.Pass.SHADOW));
    }

    @WrapOperation(method = assembler_core$RENDER_CHAR, at = @At(value = "INVOKE", target = assembler_core$RENDER, ordinal = 1))
    private void assembler_core$boldShadow(BakedSheetGlyph glyph, boolean italic, float x, float y, float z,
            Matrix4fc pose, VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original,
            @Local(ordinal = 0) float baseX) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold,
                TextEffectVertices.light(light, baseX, pose, TextEffectVertices.Pass.SHADOW));
    }

    @WrapOperation(method = assembler_core$RENDER_CHAR, at = @At(value = "INVOKE", target = assembler_core$RENDER, ordinal = 2))
    private void assembler_core$glyph(BakedSheetGlyph glyph, boolean italic, float x, float y, float z, Matrix4fc pose,
            VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original,
            @Local(ordinal = 0) float baseX) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold,
                TextEffectVertices.light(light, baseX, pose, TextEffectVertices.Pass.GLYPH));
    }

    @WrapOperation(method = assembler_core$RENDER_CHAR, at = @At(value = "INVOKE", target = assembler_core$RENDER, ordinal = 3))
    private void assembler_core$boldGlyph(BakedSheetGlyph glyph, boolean italic, float x, float y, float z,
            Matrix4fc pose, VertexConsumer buffer, int color, boolean bold, int light, Operation<Void> original,
            @Local(ordinal = 0) float baseX) {
        original.call(glyph, italic, x, y, z, pose, buffer, color, bold,
                TextEffectVertices.light(light, baseX, pose, TextEffectVertices.Pass.GLYPH));
    }

    // The vertices of a glyph are written in this order
    @ModifyArg(method = assembler_core$RENDER, at = @At(value = "INVOKE", target = assembler_core$SET_LIGHT, ordinal = 0))
    private int assembler_core$topLeft(int light) {
        return TextEffectVertices.corner(light, 0);
    }

    @ModifyArg(method = assembler_core$RENDER, at = @At(value = "INVOKE", target = assembler_core$SET_LIGHT, ordinal = 1))
    private int assembler_core$bottomLeft(int light) {
        return TextEffectVertices.corner(light, 1);
    }

    @ModifyArg(method = assembler_core$RENDER, at = @At(value = "INVOKE", target = assembler_core$SET_LIGHT, ordinal = 2))
    private int assembler_core$bottomRight(int light) {
        return TextEffectVertices.corner(light, 2);
    }

    @ModifyArg(method = assembler_core$RENDER, at = @At(value = "INVOKE", target = assembler_core$SET_LIGHT, ordinal = 3))
    private int assembler_core$topRight(int light) {
        return TextEffectVertices.corner(light, 3);
    }
}
*///?}
