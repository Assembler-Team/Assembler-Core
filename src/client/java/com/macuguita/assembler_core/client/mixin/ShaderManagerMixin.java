package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import com.macuguita.assembler_core.client.impl.text.effect.TextEffectPipelines;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
class ShaderManagerMixin {
    //? if >=26.4 {
    /^@Inject(method = "apply(Lcom/mojang/blaze3d/pipeline/PipelineBuilder;Lnet/minecraft/client/renderer/ShaderManager$PendingResults;)V",
            at = @At("TAIL"))
    ^///?} else {
    @Inject(method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("TAIL"))
    //?}
    private void assembler_core$dropEffectPipelines(CallbackInfo info) {
        TextEffectPipelines.clear();
    }
}
*///?}
