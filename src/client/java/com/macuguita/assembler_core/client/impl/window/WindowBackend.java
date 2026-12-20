package com.macuguita.assembler_core.client.impl.window;

import org.jetbrains.annotations.ApiStatus;

/**
 * Connects Dear ImGui to Minecraft's window: its size, its time and its input. Which library Minecraft makes the window
 * with differs between versions, so each has its own implementation. Render thread only.
 */
@ApiStatus.Internal
public interface WindowBackend {
    // For the version of Minecraft this was built for. The ImGui context has to exist
    static WindowBackend create() {
        //? if >=26.4 {
        /*return new SdlWindowBackend();
        *///?} else {
        return new GlfwWindowBackend();
        //?}
    }

    // From now on Dear ImGui receives the mouse, the keyboard and typed characters
    void captureInput();

    void releaseInput();

    boolean isCapturingInput();

    // Before ImGui.newFrame
    void newFrame();

    // After ImGui.render, once Dear ImGui knows what it wants from the window
    void endFrame();

    default void close() {}
}
