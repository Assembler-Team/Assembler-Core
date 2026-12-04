package com.macuguita.mod_assembler.client.impl.theme;

import com.macuguita.mod_assembler.client.api.theme.ImGuiFont;
import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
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
        font.push();
    }

    @Override
    public void pop() {
        ImGui.popFont();
        theme.pop();
    }
}
