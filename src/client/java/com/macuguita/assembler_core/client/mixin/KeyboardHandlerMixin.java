package com.macuguita.assembler_core.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.macuguita.assembler_core.client.impl.input.InputBlocker;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import net.minecraft.client.input.KeyEvent;
*///?}
//? if >=26.4 {
/*import com.macuguita.assembler_core.client.impl.window.SdlWindowBackend;
*///?} elif >=26.1 {
/*import net.minecraft.client.input.CharacterEvent;
*///?}

@Mixin(KeyboardHandler.class)
class KeyboardHandlerMixin {
    //? if >=26.1 {
    /*@WrapMethod(method = "keyPress")
    private void assembler_core$key(long handle, int action, KeyEvent event, Operation<Void> original) {
        //? if >=26.4
        //SdlWindowBackend.onKey(handle, action, event);

        if (!InputBlocker.blocksKey(event.key(), action)) original.call(handle, action, event);
    }
    *///?} else {
    @WrapMethod(method = "keyPress")
    private void assembler_core$key(long handle, int key, int scancode, int action, int modifiers,
            Operation<Void> original) {
        if (!InputBlocker.blocksKey(key, action)) original.call(handle, key, scancode, action, modifiers);
    }
    //?}

    //? if >=26.4 {
    /*// Minecraft polls SDL itself, so Dear ImGui takes its input from where Minecraft hands it out
    @WrapMethod(method = "textInput")
    private void assembler_core$text(long handle, String text, Operation<Void> original) {
        SdlWindowBackend.onText(handle, text);

        if (!InputBlocker.blocksText()) original.call(handle, text);
    }
    *///?} elif >=26.1 {
    /*@WrapMethod(method = "charTyped")
    private void assembler_core$text(long handle, CharacterEvent event, Operation<Void> original) {
        if (!InputBlocker.blocksText()) original.call(handle, event);
    }
    *///?} else {
    @WrapMethod(method = "charTyped")
    private void assembler_core$text(long handle, int codePoint, int modifiers, Operation<Void> original) {
        if (!InputBlocker.blocksText()) original.call(handle, codePoint, modifiers);
    }
    //?}
}
