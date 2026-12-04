package com.macuguita.mod_assembler.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >=26.1 {
/*import com.mojang.blaze3d.TracyFrameCapture;
import org.jspecify.annotations.Nullable;
*///?} else {
import com.mojang.blaze3d.platform.Window;
//?}

@Mixin(Minecraft.class)
class MinecraftMixin {
    // No loader event fires between the blit and the buffer swap
    //? if >=26.1 {
    /*@Definition(
            id = "flipFrame",
            method = "Lcom/mojang/blaze3d/systems/RenderSystem;flipFrame(Lcom/mojang/blaze3d/TracyFrameCapture;)V")
    @Expression("flipFrame(?)")
    @WrapOperation(method = "renderFrame", at = @At("MIXINEXTRAS:EXPRESSION"))
    private void mod_assembler$renderImGui(@Nullable TracyFrameCapture capture, Operation<Void> original) {
        ImGuiBackend.renderFrame();
        original.call(capture);
    }
    *///?} else {
    @Definition(id = "updateDisplay", method = "Lcom/mojang/blaze3d/platform/Window;updateDisplay()V")
    @Expression("?.updateDisplay()")
    @WrapOperation(method = "runTick", at = @At("MIXINEXTRAS:EXPRESSION"))
    private void mod_assembler$renderImGui(Window window, Operation<Void> original) {
        ImGuiBackend.renderFrame();
        original.call(window);
    }
    //?}
}
