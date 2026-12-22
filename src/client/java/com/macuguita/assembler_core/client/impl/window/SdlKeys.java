package com.macuguita.assembler_core.client.impl.window;

//? if >=26.4 {
/*import com.mojang.blaze3d.platform.InputConstants;
import com.macuguita.imgui.flag.ImGuiKey;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.sdl.SDLScancode;

/^*
 * Translates SDL's keys into Dear ImGui's. Letters follow the keyboard layout, so that shortcuts are where the layout
 * says; every other key, and the letters of layouts without Latin ones, go by their place on the keyboard.
 ^/
@ApiStatus.Internal
final class SdlKeys {
    private static final Int2IntMap BY_SCANCODE = new Int2IntOpenHashMap();

    static {
        BY_SCANCODE.defaultReturnValue(ImGuiKey.None);
        // SDL numbers these rows without gaps
        range(InputConstants.KEY_A, ImGuiKey.A, 26);
        range(InputConstants.KEY_1, ImGuiKey._1, 9);
        range(InputConstants.KEY_F1, ImGuiKey.F1, 12);
        range(InputConstants.KEY_F13, ImGuiKey.F13, 12);
        range(InputConstants.KEY_NUMPAD1, ImGuiKey.Keypad1, 9);
        put(InputConstants.KEY_0, ImGuiKey._0);
        put(InputConstants.KEY_NUMPAD0, ImGuiKey.Keypad0);
        put(InputConstants.KEY_TAB, ImGuiKey.Tab);
        put(InputConstants.KEY_LEFT, ImGuiKey.LeftArrow);
        put(InputConstants.KEY_RIGHT, ImGuiKey.RightArrow);
        put(InputConstants.KEY_UP, ImGuiKey.UpArrow);
        put(InputConstants.KEY_DOWN, ImGuiKey.DownArrow);
        put(InputConstants.KEY_PAGEUP, ImGuiKey.PageUp);
        put(InputConstants.KEY_PAGEDOWN, ImGuiKey.PageDown);
        put(InputConstants.KEY_HOME, ImGuiKey.Home);
        put(InputConstants.KEY_END, ImGuiKey.End);
        put(InputConstants.KEY_INSERT, ImGuiKey.Insert);
        put(InputConstants.KEY_DELETE, ImGuiKey.Delete);
        put(InputConstants.KEY_BACKSPACE, ImGuiKey.Backspace);
        put(InputConstants.KEY_SPACE, ImGuiKey.Space);
        put(InputConstants.KEY_RETURN, ImGuiKey.Enter);
        put(InputConstants.KEY_ESCAPE, ImGuiKey.Escape);
        put(InputConstants.KEY_LCONTROL, ImGuiKey.LeftCtrl);
        put(InputConstants.KEY_LSHIFT, ImGuiKey.LeftShift);
        put(InputConstants.KEY_LALT, ImGuiKey.LeftAlt);
        put(InputConstants.KEY_LGUI, ImGuiKey.LeftSuper);
        put(InputConstants.KEY_RCONTROL, ImGuiKey.RightCtrl);
        put(InputConstants.KEY_RSHIFT, ImGuiKey.RightShift);
        put(InputConstants.KEY_RALT, ImGuiKey.RightAlt);
        put(InputConstants.KEY_RGUI, ImGuiKey.RightSuper);
        put(InputConstants.KEY_APOSTROPHE, ImGuiKey.Apostrophe);
        put(InputConstants.KEY_COMMA, ImGuiKey.Comma);
        put(InputConstants.KEY_MINUS, ImGuiKey.Minus);
        put(InputConstants.KEY_PERIOD, ImGuiKey.Period);
        put(InputConstants.KEY_SLASH, ImGuiKey.Slash);
        put(InputConstants.KEY_SEMICOLON, ImGuiKey.Semicolon);
        put(InputConstants.KEY_EQUALS, ImGuiKey.Equal);
        put(InputConstants.KEY_LBRACKET, ImGuiKey.LeftBracket);
        put(InputConstants.KEY_BACKSLASH, ImGuiKey.Backslash);
        put(InputConstants.KEY_RBRACKET, ImGuiKey.RightBracket);
        put(InputConstants.KEY_GRAVE, ImGuiKey.GraveAccent);
        put(InputConstants.KEY_CAPSLOCK, ImGuiKey.CapsLock);
        put(InputConstants.KEY_SCROLLLOCK, ImGuiKey.ScrollLock);
        put(InputConstants.KEY_NUMLOCK, ImGuiKey.NumLock);
        put(InputConstants.KEY_PRINTSCREEN, ImGuiKey.PrintScreen);
        put(InputConstants.KEY_PAUSE, ImGuiKey.Pause);
        put(InputConstants.KEY_MULTIPLY, ImGuiKey.KeypadMultiply);
        put(InputConstants.KEY_ADD, ImGuiKey.KeypadAdd);
        put(InputConstants.KEY_NUMPADENTER, ImGuiKey.KeypadEnter);
        put(InputConstants.KEY_NUMPADEQUALS, ImGuiKey.KeypadEqual);
        put(SDLScancode.SDL_SCANCODE_KP_DIVIDE, ImGuiKey.KeypadDivide);
        put(SDLScancode.SDL_SCANCODE_KP_MINUS, ImGuiKey.KeypadSubtract);
        put(SDLScancode.SDL_SCANCODE_KP_PERIOD, ImGuiKey.KeypadDecimal);
        put(SDLScancode.SDL_SCANCODE_APPLICATION, ImGuiKey.Menu);
    }

    private SdlKeys() {}

    static int toImGui(int scancode, int keycode) {
        if (keycode >= 'a' && keycode <= 'z') return ImGuiKey.A + keycode - 'a';

        return BY_SCANCODE.get(scancode);
    }

    private static void put(int scancode, int key) {
        BY_SCANCODE.put(scancode, key);
    }

    private static void range(int scancode, int key, int count) {
        for (int i = 0; i < count; i++) {
            put(scancode + i, key + i);
        }
    }
}
*///?}
