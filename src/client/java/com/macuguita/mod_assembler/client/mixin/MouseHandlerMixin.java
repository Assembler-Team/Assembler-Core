package com.macuguita.mod_assembler.client.mixin;

import com.macuguita.mod_assembler.client.impl.ImGuiInputBlocker;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.1 {
/*import net.minecraft.client.input.MouseButtonInfo;
*///?}
//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.impl.platform.SdlWindowBackend;
*///?}

@Mixin(MouseHandler.class)
class MouseHandlerMixin {
    //? if >=26.4 {
    /*// Minecraft polls SDL itself, so Dear ImGui takes its input from where Minecraft hands it out
    @Inject(method = "onMove", at = @At("HEAD"))
    private void mod_assembler$move(long handle, double x, double y, double relativeX, double relativeY,
            CallbackInfo info) {
        SdlWindowBackend.onMouseMove(handle, x, y);
    }
    *///?}

    //? if >=26.1 {
    /*@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$button(long handle, MouseButtonInfo button, int action, CallbackInfo info) {
        //? if >=26.4
        //SdlWindowBackend.onMouseButton(handle, button.button(), action);

        if (ImGuiInputBlocker.blocksButton(button.button(), action)) info.cancel();
    }
    *///?} else {
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$button(long handle, int button, int action, int modifiers, CallbackInfo info) {
        if (ImGuiInputBlocker.blocksButton(button, action)) info.cancel();
    }
    //?}

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$scroll(long handle, double x, double y, CallbackInfo info) {
        //? if >=26.4
        //SdlWindowBackend.onScroll(handle, x, y);

        if (ImGuiInputBlocker.blocksScroll()) info.cancel();
    }
}
