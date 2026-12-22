package com.macuguita.assembler_core.client.impl.window;

//? if <26.4 {
import com.macuguita.assembler_core.client.impl.input.TypedText;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiIO;
import com.macuguita.imgui.flag.ImGuiConfigFlags;
import com.macuguita.imgui.glfw.ImGuiImplGlfw;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharCallback;

/**
 * Minecraft's GLFW window, through the GLFW backend of imgui-java. Its callbacks are only installed while input is
 * captured, and stand in front of Minecraft's, which still run.
 */
@ApiStatus.Internal
final class GlfwWindowBackend implements WindowBackend {
    private final long window;
    private final ImGuiImplGlfw glfwBackend = new ImGuiImplGlfw();
    private final GLFWCharCallback charCallback = GLFWCharCallback.create(this::onChar);
    private final double[] cursorX = new double[1];
    private final double[] cursorY = new double[1];
    private boolean capturingInput;
    private boolean controllingCursor;
    private boolean charCallbackInstalled;

    // In front of the character callback of imgui-java's backend, as that one does not let the characters be read
    @Nullable
    private GLFWCharCallback nextCharCallback;

    GlfwWindowBackend() {
        //? if >=26.1 {
        /*window = Minecraft.getInstance().getWindow().handle();
        *///?} else {
        window = Minecraft.getInstance().getWindow().getWindow();
        //?}

        if (!glfwBackend.init(window, false)) {
            charCallback.free();
            throw new IllegalStateException("Failed to initialize the ImGui GLFW backend");
        }
    }

    // Must not run during GLFW event polling, or a running callback gets freed
    @Override
    public void captureInput() {
        if (capturingInput) return;

        glfwBackend.installCallbacks(window);

        if (!charCallbackInstalled) {
            nextCharCallback = GLFW.glfwSetCharCallback(window, charCallback);
            charCallbackInstalled = true;
        }

        // Drop stale input state from before the callbacks were installed
        ImGuiIO io = ImGui.getIO();
        io.clearEventsQueue();
        io.clearInputKeys();
        io.clearInputMouse();

        if (GLFW.glfwGetInputMode(window, GLFW.GLFW_CURSOR) != GLFW.GLFW_CURSOR_DISABLED) {
            GLFW.glfwGetCursorPos(window, cursorX, cursorY);
            io.addMousePosEvent((float) cursorX[0], (float) cursorY[0]);
        }

        TypedText.clear();
        capturingInput = true;
    }

    @Override
    public void releaseInput() {
        if (!capturingInput) return;

        capturingInput = false;

        if (charCallbackInstalled) {
            GLFWCharCallback previous = GLFW.glfwSetCharCallback(window, nextCharCallback);

            if (previous == null || previous.address() == charCallback.address()) {
                nextCharCallback = null;
                charCallbackInstalled = false;
            } else {
                // Another mod chained a callback after ours; put it back so we never break or free it
                GLFW.glfwSetCharCallback(window, previous);
            }
        }

        TypedText.clear();
        glfwBackend.restoreCallbacks(window);

        // Reset ImGui's cursor shape only when we changed it
        if (controllingCursor) {
            GLFW.glfwSetCursor(window, 0L);
            controllingCursor = false;
        }
    }

    @Override
    public boolean isCapturingInput() {
        return capturingInput;
    }

    @Override
    public void newFrame() {
        glfwBackend.newFrame();
    }

    @Override
    public void endFrame() {
        boolean controls = capturingInput && !ImGui.getIO().hasConfigFlags(ImGuiConfigFlags.NoMouseCursorChange);

        // Dear ImGui's cursor shape must not stay once it stops choosing
        if (controllingCursor && !controls) GLFW.glfwSetCursor(window, 0L);

        controllingCursor = controls;
    }

    @Override
    public void close() {
        releaseInput();
        glfwBackend.shutdown();

        if (!charCallbackInstalled) charCallback.free();
    }

    private void onChar(long window, int codePoint) {
        if (capturingInput) TypedText.append(codePoint);

        if (nextCharCallback != null) nextCharCallback.invoke(window, codePoint);
    }
}
//?}
