package com.macuguita.mod_assembler.client.impl.theme;

import com.macuguita.mod_assembler.client.api.theme.ImGuiFont;
import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import imgui.ImGui;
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
