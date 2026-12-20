package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import com.macuguita.assembler_core.client.impl.text.effect.TextEffectPipelines;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Minecraft updates this once a frame before drawing, also while the game is paused
@Mixin(GlobalSettingsUniform.class)
class GlobalSettingsUniformMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void assembler_core$updateEffectTime(CallbackInfo info) {
        TextEffectPipelines.updateTime();
    }
}
*///?}
