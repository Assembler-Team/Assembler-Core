package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GlyphRenderTypes.class)
class GlyphRenderTypesMixin {
    @ModifyReturnValue(method = "createForIntensityTexture", at = @At("RETURN"))
    private static GlyphRenderTypes mod_assembler$noteIntensity(GlyphRenderTypes types,
            @Local(argsOnly = true) ResourceLocation texture) {
        TextEffectPipelines.registerIntensity(types, texture);

        return types;
    }

    @ModifyReturnValue(method = "createForColorTexture", at = @At("RETURN"))
    private static GlyphRenderTypes mod_assembler$noteColor(GlyphRenderTypes types,
            @Local(argsOnly = true) ResourceLocation texture) {
        TextEffectPipelines.registerColor(types, texture);

        return types;
    }
}
*///?}
