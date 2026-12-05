package com.macuguita.mod_assembler.client.mixin;

import com.macuguita.mod_assembler.client.impl.ImGuiInputBlocker;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.1 {
/*import net.minecraft.client.input.KeyEvent;
*///?}
//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.impl.platform.SdlWindowBackend;
*///?} elif >=26.1 {
/*import net.minecraft.client.input.CharacterEvent;
*///?}

@Mixin(KeyboardHandler.class)
class KeyboardHandlerMixin {
    //? if >=26.1 {
    /*@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$key(long handle, int action, KeyEvent event, CallbackInfo info) {
        //? if >=26.4
        //SdlWindowBackend.onKey(handle, action, event);

        if (ImGuiInputBlocker.blocksKey(event.key(), action)) info.cancel();
    }
    *///?} else {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$key(long handle, int key, int scancode, int action, int modifiers, CallbackInfo info) {
        if (ImGuiInputBlocker.blocksKey(key, action)) info.cancel();
    }
    //?}

    //? if >=26.4 {
    /*// Minecraft polls SDL itself, so Dear ImGui takes its input from where Minecraft hands it out
    @Inject(method = "textInput", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$text(long handle, String text, CallbackInfo info) {
        SdlWindowBackend.onText(handle, text);

        if (ImGuiInputBlocker.blocksText()) info.cancel();
    }
    *///?} elif >=26.1 {
    /*@Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$text(long handle, CharacterEvent event, CallbackInfo info) {
        if (ImGuiInputBlocker.blocksText()) info.cancel();
    }
    *///?} else {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$text(long handle, int codePoint, int modifiers, CallbackInfo info) {
        if (ImGuiInputBlocker.blocksText()) info.cancel();
    }
    //?}
}
