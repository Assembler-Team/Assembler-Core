package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.4 {
/^import com.mojang.renderpearl.api.commands.RenderPass;
^///?} else {
import com.mojang.blaze3d.systems.RenderPass;
//?}

@Mixin(RenderSystem.class)
class RenderSystemMixin {
    @Inject(method = "bindDefaultUniforms", at = @At("TAIL"))
    private static void mod_assembler$bindEffectTime(RenderPass pass, CallbackInfo info) {
        TextEffectPipelines.bind(pass);
    }
}
*///?}
