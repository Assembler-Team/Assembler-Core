package com.macuguita.mod_assembler.client.mixin;

//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.macuguita.mod_assembler.client.impl.render.GuiCanvas;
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
    @WrapOperation(
            method = "draw",
            //? if >=26.4 {
            /^at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private RenderTarget mod_assembler$canvasTarget(GameRenderer owner, Operation<RenderTarget> original) {
            ^///?} else {
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private RenderTarget mod_assembler$canvasTarget(Minecraft owner, Operation<RenderTarget> original) {
            //?}
        RenderTarget canvas = GuiCanvas.targetOf((GuiRenderer) (Object) this);

        return canvas != null ? canvas : original.call(owner);
    }
}
*///?}
