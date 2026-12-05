package com.macuguita.mod_assembler.client.mixin;

//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.impl.text.effect.TextEffectPipelines;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The shaders of text effects are made while the game runs, so they are in no resource pack for Minecraft to find
@Mixin(ShaderManager.Configs.class)
class ShaderManagerConfigsMixin {
    @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$effectSource(ResourceLocation id, ShaderType type, CallbackInfoReturnable<String> info) {
        String source = TextEffectPipelines.source(id, type);

        if (source != null) info.setReturnValue(source);
    }
}
*///?}
