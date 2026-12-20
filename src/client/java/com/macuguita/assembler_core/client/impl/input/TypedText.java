package com.macuguita.assembler_core.client.impl.input;

import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import org.jetbrains.annotations.ApiStatus;

/**
 * The characters typed since the last frame, kept for widgets that are not Dear ImGui's: imgui-java does not let them
 * read ImGui's own. The window backend adds them while it captures input. Render thread only.
 */
@ApiStatus.Internal
public final class TypedText {
    private static final StringBuilder TYPED = new StringBuilder();

    private TypedText() {}

    public static String get() {
        ImGuiBackend.requireFrame();

        return TYPED.isEmpty() ? "" : TYPED.toString();
    }

    public static void append(int codePoint) {
        TYPED.appendCodePoint(codePoint);
    }

    public static void clear() {
        TYPED.setLength(0);
    }
}
