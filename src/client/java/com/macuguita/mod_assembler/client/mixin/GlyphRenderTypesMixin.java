package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GlyphRenderTypes.class)
class GlyphRenderTypesMixin {
    //? if >=26.4 {
    /^@ModifyReturnValue(method = "createForGrayscaleTexture", at = @At("RETURN"))
    ^///?} else {
    @ModifyReturnValue(method = "createForIntensityTexture", at = @At("RETURN"))
    //?}
    private static GlyphRenderTypes mod_assembler$noteIntensity(GlyphRenderTypes types, ResourceLocation texture) {
        TextEffectPipelines.register(types.normal(), texture, true);

        return types;
    }

    @ModifyReturnValue(method = "createForColorTexture", at = @At("RETURN"))
    private static GlyphRenderTypes mod_assembler$noteColor(GlyphRenderTypes types, ResourceLocation texture) {
        TextEffectPipelines.register(types.normal(), texture, false);

        return types;
    }
}
*///?}
