package com.macuguita.mod_assembler.client.mixin;

//? if >=26.4 {
/*import com.macuguita.mod_assembler.client.impl.platform.SdlWindowBackend;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
class WindowMixin {
    // Minecraft remembers the cursor it last chose, so keeping it from choosing leaves that memory right
    @Inject(method = "selectCursor", at = @At("HEAD"), cancellable = true)
    private void mod_assembler$leaveCursorAlone(CursorType cursor, CallbackInfo info) {
        if (SdlWindowBackend.controlsCursor()) info.cancel();
    }
}
*///?}
