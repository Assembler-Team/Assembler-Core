package com.macuguita.assembler_core.client.mixin;

//? if >=26.4 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.macuguita.assembler_core.client.impl.text.effect.TextEffectPipelines;
import com.mojang.blaze3d.shaders.ShaderType;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

// The shaders of text effects are made while the game runs, so they are in no resource pack for Minecraft to find
@Mixin(ShaderManager.Configs.class)
class ShaderManagerConfigsMixin {
    @WrapMethod(method = "getShader")
    private @Nullable String assembler_core$effectSource(ResourceLocation id, ShaderType type,
            Operation<@Nullable String> original) {
        return TextEffectPipelines.source(id, type).orElseGet(() -> original.call(id, type));
    }
}
*///?}
