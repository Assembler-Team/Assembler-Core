package com.macuguita.assembler_core.client.mixin;

//? if >=26.1 {
/*import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.macuguita.assembler_core.client.impl.render.GuiCanvas;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=26.4 {
/^import net.minecraft.client.renderer.GameRenderer;
^///?} else {
import net.minecraft.client.Minecraft;
//?}

// A renderer of Minecraft's GUI always draws onto the screen, so the one for ImGuiCanvas is pointed elsewhere
@Mixin(GuiRenderer.class)
class GuiRendererMixin {
    //? if >=26.4 {
    /^@Definition(
            id = "mainTarget",
            method = "Lnet/minecraft/client/renderer/GameRenderer;mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;")
    @Expression("?.mainTarget()")
    @WrapOperation(method = "draw", at = @At("MIXINEXTRAS:EXPRESSION"))
    private RenderTarget assembler_core$canvasTarget(GameRenderer owner, Operation<RenderTarget> original) {
    ^///?} else {
    @Definition(
            id = "mainTarget",
            method = "Lnet/minecraft/client/Minecraft;getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;")
    @Expression("?.mainTarget()")
    @WrapOperation(method = "draw", at = @At("MIXINEXTRAS:EXPRESSION"))
    private RenderTarget assembler_core$canvasTarget(Minecraft owner, Operation<RenderTarget> original) {
    //?}
        return GuiCanvas.targetOf((GuiRenderer) (Object) this).orElseGet(() -> original.call(owner));
    }
}
*///?}
