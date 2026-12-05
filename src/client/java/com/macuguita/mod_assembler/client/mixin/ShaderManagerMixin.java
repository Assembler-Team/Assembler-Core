package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
class ShaderManagerMixin {
    @Inject(method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("TAIL"))
    private void mod_assembler$dropEffectPipelines(CallbackInfo info) {
        TextEffectPipelines.clear();
    }
}
*///?}
