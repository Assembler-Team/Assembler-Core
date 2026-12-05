package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Minecraft updates this once a frame before drawing, also while the game is paused
@Mixin(GlobalSettingsUniform.class)
class GlobalSettingsUniformMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void mod_assembler$updateEffectTime(CallbackInfo info) {
        TextEffectPipelines.updateTime();
    }
}
*///?}
