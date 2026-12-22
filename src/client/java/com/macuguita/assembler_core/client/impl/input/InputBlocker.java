package com.macuguita.assembler_core.client.impl.input;

import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiIO;
import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.jetbrains.annotations.ApiStatus;

/**
 * Decides what input a screen under Dear ImGui's windows does not get, going by what Dear ImGui wanted in its last
 * frame. Mixins ask before Minecraft handles the input. A screen that got a press also gets its release, and one that
 * did not gets neither. Render thread only.
 */
@ApiStatus.Internal
public final class InputBlocker {
    private static final IntSet BUTTONS = new IntOpenHashSet();
    private static final IntSet KEYS = new IntOpenHashSet();

    private static boolean overScreen;

    private InputBlocker() {}

    // Whether Dear ImGui is drawn over a screen that is not its own, which is the only time anything is blocked
    public static void setOverScreen(boolean over) {
        overScreen = over;

        if (!over) {
            BUTTONS.clear();
            KEYS.clear();
        }
    }

    public static boolean blocksButton(int button, int action) {
        return blocks(BUTTONS, button, action, wantsMouse());
    }

    public static boolean blocksScroll() {
        return wantsMouse();
    }

    public static boolean blocksKey(int key, int action) {
        return blocks(KEYS, key, action, wantsKeyboard());
    }

    public static boolean blocksText() {
        return wantsKeyboard();
    }

    private static boolean blocks(IntSet held, int code, int action, boolean wanted) {
        if (action == InputConstants.RELEASE) return held.remove(code);

        if (action != InputConstants.PRESS) return wanted || held.contains(code);

        if (wanted) {
            held.add(code);
        } else {
            held.remove(code);
        }

        return wanted;
    }

    private static boolean wantsMouse() {
        return overScreen && ImGui.getIO().getWantCaptureMouse();
    }

    private static boolean wantsKeyboard() {
        if (!overScreen) return false;

        ImGuiIO io = ImGui.getIO();

        return io.getWantCaptureKeyboard() || io.getWantTextInput();
    }
}
