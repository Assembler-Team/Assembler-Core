package com.macuguita.assembler_core.client.impl.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.4 {
/*import java.util.Objects;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import org.joml.Vector4f;
*///?} elif >=26.1 {
/*import java.util.Objects;

import com.mojang.blaze3d.systems.RenderSystem;
*///?} elif >=1.21 {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4fStack;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
*///?}

/**
 * Shared version-specific helpers for offscreen render targets and GUI model-view setup. Render thread only.
 */
@ApiStatus.Internal
final class RenderTargets {
    private RenderTargets() {}

    static RenderTarget createTextureTarget(String name, int width, int height) {
        //? if >=26.4 {
        /*return new TextureTarget(name, width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        *///?} elif >=26.1 {
        /*return new TextureTarget(name, width, height, true);
        *///?} else {
        RenderTarget target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);

        return target;
        //?}
    }

    //? if >=26.1 {
    /*static void clearColorAndDepth(RenderTarget target) {
        //? if >=26.4 {
        /^// Depth runs backwards, from 1 close by to 0 far away
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(Objects.requireNonNull(target.getColorTexture(), "color texture"),
                        new Vector4f(0.0F), Objects.requireNonNull(target.getDepthTexture(), "depth texture"), 0.0);
        ^///?} else {
        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(Objects.requireNonNull(target.getColorTexture(), "color texture"), 0,
                        Objects.requireNonNull(target.getDepthTexture(), "depth texture"), 1.0);
        //?}
    }
    *///?} else {
    static void pushGuiModelView(float cameraDistance) {
        //? if >=1.21 {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        modelView.translation(0.0F, 0.0F, -cameraDistance);
        //?} else {
        /*PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.setIdentity();
        modelView.translate(0.0F, 0.0F, -cameraDistance);
        *///?}
        RenderSystem.applyModelViewMatrix();
    }

    static void popGuiModelView() {
        //? if >=1.21 {
        RenderSystem.getModelViewStack().popMatrix();
        //?} else {
        /*RenderSystem.getModelViewStack().popPose();
        *///?}
        RenderSystem.applyModelViewMatrix();
    }
    //?}
}
