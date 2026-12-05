package com.macuguita.mod_assembler.client.mixin;

//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.impl.platform.SdlWindowBackend;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
class MouseHandlerMixin {
    @Inject(method = "onMove", at = @At("HEAD"))
    private void mod_assembler$move(long handle, double x, double y, double relativeX, double relativeY,
            CallbackInfo info) {
        SdlWindowBackend.onMouseMove(handle, x, y);
    }

    @Inject(method = "onButton", at = @At("HEAD"))
    private void mod_assembler$button(long handle, MouseButtonInfo button, int action, CallbackInfo info) {
        SdlWindowBackend.onMouseButton(handle, button.button(), action);
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void mod_assembler$scroll(long handle, double x, double y, CallbackInfo info) {
        SdlWindowBackend.onScroll(handle, x, y);
    }
}
*///?}
