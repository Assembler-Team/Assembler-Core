package com.macuguita.mod_assembler.client.impl;

import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharCallback;

/**
 * The characters typed since the last frame, kept for widgets that are not Dear ImGui's: imgui-java does not let them
 * read ImGui's own. While installed, it stands in front of the callback of the ImGui GLFW backend and passes everything
 * on to it. Render thread only.
 */
@ApiStatus.Internal
public final class ImGuiTypedText {
    private static final StringBuilder TYPED = new StringBuilder();

    @Nullable
    private static GLFWCharCallback next;

    private ImGuiTypedText() {}

    public static String get() {
        ImGuiBackend.requireFrame();

        return TYPED.isEmpty() ? "" : TYPED.toString();
    }

    // To be called right after the ImGui backend installed its callbacks
    static void install(long window) {
        next = GLFW.glfwSetCharCallback(window, GLFWCharCallback.create(ImGuiTypedText::onChar));
    }

    // To be called right before the ImGui backend restores its callbacks
    static void uninstall(long window) {
        GLFWCharCallback own = GLFW.glfwSetCharCallback(window, next);

        if (own != null) own.free();

        next = null;
        clear();
    }

    static void clear() {
        TYPED.setLength(0);
    }

    private static void onChar(long window, int codePoint) {
        TYPED.appendCodePoint(codePoint);

        if (next != null) next.invoke(window, codePoint);
    }
}
