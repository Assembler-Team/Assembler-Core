package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import com.macuguita.assembler_core.client.impl.text.effect.TextEffectPipelines;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
class RenderSystemMixin {
    @Inject(method = "bindDefaultUniforms", at = @At("TAIL"))
    private static void assembler_core$bindEffectTime(RenderPass pass, CallbackInfo info) {
        TextEffectPipelines.bind(pass);
    }
}
*///?}
