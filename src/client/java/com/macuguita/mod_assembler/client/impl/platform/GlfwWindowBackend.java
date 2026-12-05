package com.macuguita.mod_assembler.client.impl.platform;

//? if <26.4 {
import com.macuguita.mod_assembler.client.impl.ImGuiTypedText;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.flag.ImGuiConfigFlags;
import imgui.glfw.ImGuiImplGlfw;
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
    private final double[] cursorX = new double[1];
    private final double[] cursorY = new double[1];
    private boolean capturingInput;
    private boolean controllingCursor;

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
            throw new IllegalStateException("Failed to initialize the ImGui GLFW backend");
        }
    }

    // Must not run during GLFW event polling, or a running callback gets freed
    @Override
    public void captureInput() {
        if (capturingInput) return;

        glfwBackend.installCallbacks(window);
        nextCharCallback = GLFW.glfwSetCharCallback(window, GLFWCharCallback.create(this::onChar));

        // Drop stale input state from before the callbacks were installed
        ImGuiIO io = ImGui.getIO();
        io.clearEventsQueue();
        io.clearInputKeys();
        io.clearInputMouse();
        GLFW.glfwGetCursorPos(window, cursorX, cursorY);
        io.addMousePosEvent((float) cursorX[0], (float) cursorY[0]);
        ImGuiTypedText.clear();
        capturingInput = true;
    }

    @Override
    public void releaseInput() {
        if (!capturingInput) return;

        GLFWCharCallback own = GLFW.glfwSetCharCallback(window, nextCharCallback);

        if (own != null) own.free();

        nextCharCallback = null;
        ImGuiTypedText.clear();
        glfwBackend.restoreCallbacks(window);
        // Reset ImGui's cursor shape
        GLFW.glfwSetCursor(window, 0L);
        controllingCursor = false;
        capturingInput = false;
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

    private void onChar(long window, int codePoint) {
        ImGuiTypedText.append(codePoint);

        if (nextCharCallback != null) nextCharCallback.invoke(window, codePoint);
    }
}
//?}
