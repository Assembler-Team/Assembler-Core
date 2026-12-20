package com.macuguita.assembler_core.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.4 {
/*import com.macuguita.assembler_core.client.impl.gpu.BlazeGpuBackend;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuSurface;
*///?} elif >=26.1 {
/*import com.mojang.blaze3d.TracyFrameCapture;
import org.jspecify.annotations.Nullable;
*///?} else {
import com.mojang.blaze3d.platform.Window;
//?}

@Mixin(Minecraft.class)
class MinecraftMixin {
    // No loader event fires between Minecraft finishing its frame and showing it
    //? if >=26.4 {
    /*@Definition(
            id = "blitFromTexture",
            method = "Lcom/mojang/renderpearl/api/device/GpuSurface;blitFromTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V")
    @Expression("?.blitFromTexture(?, ?)")
    @WrapOperation(method = "renderFrame", at = @At("MIXINEXTRAS:EXPRESSION"))
    private void assembler_core$renderImGui(GpuSurface surface, CommandEncoder encoder, GpuTextureView image,
            Operation<Void> original) {
        ImGuiBackend.renderFrame();
        original.call(surface, encoder, BlazeGpuBackend.takePresented(image));
    }
    *///?} elif >=26.1 {
    /*@Definition(
            id = "flipFrame",
            method = "Lcom/mojang/blaze3d/systems/RenderSystem;flipFrame(Lcom/mojang/blaze3d/TracyFrameCapture;)V")
    @Expression("flipFrame(?)")
    @WrapOperation(method = "renderFrame", at = @At("MIXINEXTRAS:EXPRESSION"))
    private void assembler_core$renderImGui(@Nullable TracyFrameCapture capture, Operation<Void> original) {
        ImGuiBackend.renderFrame();
        original.call(capture);
    }
    *///?} else {
    @Definition(id = "updateDisplay", method = "Lcom/mojang/blaze3d/platform/Window;updateDisplay()V")
    @Expression("?.updateDisplay()")
    @WrapOperation(method = "runTick", at = @At("MIXINEXTRAS:EXPRESSION"))
    private void assembler_core$renderImGui(Window window, Operation<Void> original) {
        ImGuiBackend.renderFrame();
        original.call(window);
    }
    //?}

    @Inject(method = "close", at = @At("HEAD"))
    private void assembler_core$shutdownImGui(CallbackInfo info) {
        ImGuiBackend.shutdown();
    }
}
