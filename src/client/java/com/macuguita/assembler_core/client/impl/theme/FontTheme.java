package com.macuguita.assembler_core.client.impl.theme;

import com.macuguita.assembler_core.client.api.theme.ImGuiFont;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.imgui.ImGui;
import org.jetbrains.annotations.ApiStatus;

/**
 * A theme with a font of its own.
 */
@ApiStatus.Internal
public record FontTheme(ImGuiTheme theme, ImGuiFont font) implements ImGuiTheme {
    @Override
    public void push() {
        theme.push();

        try {
            font.push();
        } catch (RuntimeException e) {
            theme.pop();
            throw e;
        }
    }

    @Override
    public void pop() {
        ImGuiBackend.requireFrame();
        ImGui.popFont();
        theme.pop();
    }
}
