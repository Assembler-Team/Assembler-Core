package com.macuguita.assembler_core.client.mixin;

//? if >=26.4 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.macuguita.assembler_core.client.impl.window.SdlWindowBackend;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Window.class)
class WindowMixin {
    // Minecraft remembers the cursor it last chose, so keeping it from choosing leaves that memory right
    @WrapMethod(method = "selectCursor")
    private void assembler_core$leaveCursorAlone(CursorType cursor, Operation<Void> original) {
        if (!SdlWindowBackend.controlsCursor()) original.call(cursor);
    }
}
*///?}
