package com.macuguita.assembler_core.client.impl.window;

//? if >=26.4 {
/*import java.nio.FloatBuffer;

import com.macuguita.assembler_core.client.impl.input.TypedText;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiIO;
import com.macuguita.imgui.callback.ImStrConsumer;
import com.macuguita.imgui.callback.ImStrSupplier;
import com.macuguita.imgui.flag.ImGuiBackendFlags;
import com.macuguita.imgui.flag.ImGuiConfigFlags;
import com.macuguita.imgui.flag.ImGuiKey;
import com.macuguita.imgui.flag.ImGuiMouseCursor;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;

/^*
 * Minecraft's SDL window. imgui-java has no backend for SDL, so this is one.
 *
 * <p>Minecraft polls SDL's events itself, so they are taken from where it hands them out, by mixins calling the
 * {@code on} methods. Minecraft still handles every one of them. Render thread only.
 ^/
@ApiStatus.Internal
public final class SdlWindowBackend implements WindowBackend {
    @Nullable
    private static SdlWindowBackend capturing;

    // System cursors by Dear ImGui's cursor, made as they are first needed
    private final long[] cursors = new long[ImGuiMouseCursor.COUNT];
    // Kept, as Dear ImGui holds on to them
    private final ImStrConsumer setClipboard = new ImStrConsumer() {
        @Override
        public void accept(String text) {
            Minecraft.getInstance().keyboardHandler.setClipboard(text);
        }
    };
    private final ImStrSupplier getClipboard = new ImStrSupplier() {
        @Override
        public String get() {
            return Minecraft.getInstance().keyboardHandler.getClipboard();
        }
    };
    private long lastFrame;
    private boolean focused = true;
    // ImGuiMouseCursor.COUNT while Minecraft's choice is showing
    private int shownCursor = ImGuiMouseCursor.COUNT;

    SdlWindowBackend() {
        ImGuiIO io = ImGui.getIO();
        io.setBackendPlatformName("assembler_core_sdl");
        io.addBackendFlags(ImGuiBackendFlags.HasMouseCursors);
        io.setSetClipboardTextFn(setClipboard);
        io.setGetClipboardTextFn(getClipboard);
    }

    @Override
    public void captureInput() {
        if (capturing == this) return;

        // Drop stale input state from before input was captured
        ImGuiIO io = ImGui.getIO();
        io.clearEventsQueue();
        io.clearInputKeys();
        io.clearInputMouse();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer x = stack.mallocFloat(1);
            FloatBuffer y = stack.mallocFloat(1);
            SDLMouse.SDL_GetMouseState(x, y);
            io.addMousePosEvent(x.get(0), y.get(0));
        }

        TypedText.clear();
        capturing = this;
    }

    @Override
    public void releaseInput() {
        if (capturing != this) return;

        capturing = null;
        TypedText.clear();
        Minecraft.getInstance().textInputManager().stopTextInput(this);

        returnCursor();
    }

    // Minecraft picks its own cursor again as soon as it wants another one than before
    private void returnCursor() {
        if (shownCursor == ImGuiMouseCursor.COUNT) return;

        int previous = shownCursor;
        shownCursor = ImGuiMouseCursor.COUNT;

        if (previous == ImGuiMouseCursor.None) SDLMouse.SDL_ShowCursor();

        SDLMouse.SDL_SetCursor(SDLMouse.SDL_GetDefaultCursor());
    }

    @Override
    public boolean isCapturingInput() {
        return capturing == this;
    }

    @Override
    public void newFrame() {
        Window window = Minecraft.getInstance().getWindow();
        ImGuiIO io = ImGui.getIO();
        int width = window.getScreenWidth();
        int height = window.getScreenHeight();
        io.setDisplaySize(width, height);

        if (width > 0 && height > 0) {
            io.setDisplayFramebufferScale((float) window.getWidth() / width, (float) window.getHeight() / height);
        }

        long now = System.nanoTime();
        // Dear ImGui requires time to pass between frames
        io.setDeltaTime(lastFrame == 0L ? 1.0F / 60.0F : Math.max(1.0E-5F, (now - lastFrame) / 1.0E9F));
        lastFrame = now;

        if (window.isFocused() != focused) {
            focused = window.isFocused();
            io.addFocusEvent(focused);
        }
    }

    @Override
    public void endFrame() {
        if (capturing != this) return;

        // SDL only reports typed characters while asked to. Where a screen already asks, taking over would end its
        // request along with ours
        Minecraft mc = Minecraft.getInstance();

        if (!ImGui.getIO().getWantTextInput()) {
            mc.textInputManager().stopTextInput(this);
        } else if (!SDLKeyboard.SDL_TextInputActive(mc.getWindow().handle())) {
            mc.textInputManager().startTextInput(this);
        }

        if (controlsCursor()) {
            showCursor(ImGui.getMouseCursor());
        } else {
            returnCursor();
        }
    }

    @Override
    public void close() {
        releaseInput();

        for (int i = 0; i < cursors.length; i++) {
            if (cursors[i] != 0L) {
                SDLMouse.SDL_DestroyCursor(cursors[i]);
                cursors[i] = 0L;
            }
        }
    }

    private void showCursor(int cursor) {
        if (cursor < 0) {
            if (shownCursor == ImGuiMouseCursor.None) return;

            shownCursor = ImGuiMouseCursor.None;
            SDLMouse.SDL_HideCursor();
            return;
        }

        int clamped = cursor < ImGuiMouseCursor.COUNT ? cursor : ImGuiMouseCursor.Arrow;

        if (clamped == shownCursor) return;

        shownCursor = clamped;

        if (cursors[clamped] == 0L) cursors[clamped] = SDLMouse.SDL_CreateSystemCursor(systemCursor(clamped));

        SDLMouse.SDL_ShowCursor();
        SDLMouse.SDL_SetCursor(cursors[clamped] != 0L ? cursors[clamped] : SDLMouse.SDL_GetDefaultCursor());
    }

    private static int systemCursor(int cursor) {
        return switch (cursor) {
            case ImGuiMouseCursor.TextInput -> SDLMouse.SDL_SYSTEM_CURSOR_TEXT;
            case ImGuiMouseCursor.ResizeAll -> SDLMouse.SDL_SYSTEM_CURSOR_MOVE;
            case ImGuiMouseCursor.ResizeNS -> SDLMouse.SDL_SYSTEM_CURSOR_NS_RESIZE;
            case ImGuiMouseCursor.ResizeEW -> SDLMouse.SDL_SYSTEM_CURSOR_EW_RESIZE;
            case ImGuiMouseCursor.ResizeNESW -> SDLMouse.SDL_SYSTEM_CURSOR_NESW_RESIZE;
            case ImGuiMouseCursor.ResizeNWSE -> SDLMouse.SDL_SYSTEM_CURSOR_NWSE_RESIZE;
            case ImGuiMouseCursor.Hand -> SDLMouse.SDL_SYSTEM_CURSOR_POINTER;
            case ImGuiMouseCursor.NotAllowed -> SDLMouse.SDL_SYSTEM_CURSOR_NOT_ALLOWED;
            default -> SDLMouse.SDL_SYSTEM_CURSOR_DEFAULT;
        };
    }

    // Whether Dear ImGui decides what the cursor looks like, in which case Minecraft must leave it alone
    public static boolean controlsCursor() {
        return capturing != null && !ImGui.getIO().hasConfigFlags(ImGuiConfigFlags.NoMouseCursorChange);
    }

    public static void onKey(long handle, int action, KeyEvent event) {
        if (!isFor(handle)) return;

        ImGuiIO io = ImGui.getIO();
        int modifiers = event.modifiers();
        io.addKeyEvent(ImGuiKey.ImGuiMod_Ctrl, (modifiers & InputConstants.MOD_CONTROL) != 0);
        io.addKeyEvent(ImGuiKey.ImGuiMod_Shift, (modifiers & InputConstants.MOD_SHIFT) != 0);
        io.addKeyEvent(ImGuiKey.ImGuiMod_Alt, (modifiers & InputConstants.MOD_ALT) != 0);
        io.addKeyEvent(ImGuiKey.ImGuiMod_Super, (modifiers & InputConstants.MOD_SUPER) != 0);

        // Dear ImGui repeats held keys on its own
        if (action == InputConstants.REPEAT) return;

        int key = SdlKeys.toImGui(event.key(), event.keycode());

        if (key != ImGuiKey.None) io.addKeyEvent(key, action == InputConstants.PRESS);
    }

    public static void onText(long handle, String text) {
        if (!isFor(handle)) return;

        text.codePoints().forEach(TypedText::append);
        ImGui.getIO().addInputCharactersUTF8(text);
    }

    public static void onMouseMove(long handle, double x, double y) {
        if (isFor(handle)) ImGui.getIO().addMousePosEvent((float) x, (float) y);
    }

    public static void onMouseButton(long handle, int button, int action) {
        if (!isFor(handle)) return;

        int index = switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            case InputConstants.MOUSE_BUTTON_4 -> 3;
            case InputConstants.MOUSE_BUTTON_5 -> 4;
            default -> -1;
        };

        if (index >= 0) ImGui.getIO().addMouseButtonEvent(index, action == InputConstants.PRESS);
    }

    public static void onScroll(long handle, double x, double y) {
        // SDL counts to the right as positive, Dear ImGui to the left
        if (isFor(handle)) ImGui.getIO().addMouseWheelEvent((float) -x, (float) y);
    }

    private static boolean isFor(long handle) {
        return capturing != null && handle == Minecraft.getInstance().getWindow().handle();
    }
}
*///?}
