package com.macuguita.mod_assembler.client.impl.widget;

import com.macuguita.mod_assembler.client.impl.Tints;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import org.jetbrains.annotations.ApiStatus;

/**
 * Tooltips that stay dark with light text on a light panel, whose colors they would otherwise take, so that colored
 * names stay readable. Elsewhere they look as the theme's.
 */
@ApiStatus.Internal
public final class Tooltips {
    private static final int BACKGROUND = 0x1A0A1F;
    private static final int TEXT = 0xFFFFFF;

    private Tooltips() {}

    public static void begin() {
        if (PanelWindows.isOnLightPanel()) {
            ImGui.pushStyleColor(ImGuiCol.PopupBg, Tints.of(BACKGROUND, 0.94F));
            ImGui.pushStyleColor(ImGuiCol.Text, Tints.of(TEXT, 1.0F));
        }

        ImGui.beginTooltip();
    }

    public static void end() {
        ImGui.endTooltip();

        if (PanelWindows.isOnLightPanel()) ImGui.popStyleColor(2);
    }
}
