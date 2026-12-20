package com.macuguita.assembler_core.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.macuguita.assembler_core.client.impl.input.InputBlocker;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import net.minecraft.client.input.MouseButtonInfo;
*///?}
//? if >=26.4 {
/*import com.macuguita.assembler_core.client.impl.window.SdlWindowBackend;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(MouseHandler.class)
class MouseHandlerMixin {
    //? if >=26.4 {
    /*// Minecraft polls SDL itself, so Dear ImGui takes its input from where Minecraft hands it out
    @Inject(method = "onMove", at = @At("HEAD"))
    private void assembler_core$move(long handle, double x, double y, double relativeX, double relativeY,
            CallbackInfo info) {
        SdlWindowBackend.onMouseMove(handle, x, y);
    }
    *///?}

    //? if >=26.1 {
    /*@WrapMethod(method = "onButton")
    private void assembler_core$button(long handle, MouseButtonInfo button, int action, Operation<Void> original) {
        //? if >=26.4
        //SdlWindowBackend.onMouseButton(handle, button.button(), action);

        if (!InputBlocker.blocksButton(button.button(), action)) original.call(handle, button, action);
    }
    *///?} else {
    @WrapMethod(method = "onPress")
    private void assembler_core$button(long handle, int button, int action, int modifiers, Operation<Void> original) {
        if (!InputBlocker.blocksButton(button, action)) original.call(handle, button, action, modifiers);
    }
    //?}

    @WrapMethod(method = "onScroll")
    private void assembler_core$scroll(long handle, double x, double y, Operation<Void> original) {
        //? if >=26.4
        //SdlWindowBackend.onScroll(handle, x, y);

        if (!InputBlocker.blocksScroll()) original.call(handle, x, y);
    }
}
