package com.macuguita.mod_assembler.client.mixin;

//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.impl.platform.SdlWindowBackend;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Minecraft polls SDL itself, so Dear ImGui takes its input from where Minecraft hands it out
@Mixin(KeyboardHandler.class)
class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void mod_assembler$key(long handle, int action, KeyEvent event, CallbackInfo info) {
        SdlWindowBackend.onKey(handle, action, event);
    }

    @Inject(method = "textInput", at = @At("HEAD"))
    private void mod_assembler$text(long handle, String text, CallbackInfo info) {
        SdlWindowBackend.onText(handle, text);
    }
}
*///?}
