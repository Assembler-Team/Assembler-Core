package com.macuguita.assembler_core.client.impl.theme;

import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import org.jetbrains.annotations.ApiStatus;

/**
 * What a theme that stands on its own is built on: it leaves ImGui's style as it is, and undoes what surrounding
 * themes did to the textured widgets.
 */
@ApiStatus.Internal
enum RootTheme implements ImGuiTheme {
    INSTANCE;

    @Override
    public void push() {
        ThemeLook.push(BuiltinThemes.DEFAULT_LOOK);
    }

    @Override
    public void pop() {
        ThemeLook.pop();
    }
}
