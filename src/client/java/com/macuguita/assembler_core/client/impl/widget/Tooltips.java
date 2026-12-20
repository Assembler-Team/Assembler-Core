package com.macuguita.assembler_core.client.impl.widget;

import java.util.Optional;

import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import org.jetbrains.annotations.ApiStatus;

/**
 * Tooltips that stay dark with light text on a light panel, whose colors they would otherwise take, so that colored
 * names stay readable. Elsewhere they look as the theme's.
 */
@ApiStatus.Internal
public final class Tooltips {
    private static final int BACKGROUND = 0x1A0A1F;
    private static final int TEXT = 0xFFFFFF;

    private static int darkTooltipDepth;

    private Tooltips() {}

    public static void resetFrame() {
        darkTooltipDepth = 0;
    }

    public static void begin() {
        ImGuiBackend.requireFrame();

        if (PanelWindows.isOnLightPanel()) {
            ImGui.pushStyleColor(ImGuiCol.PopupBg, Tints.of(BACKGROUND, 0.94F));
            ImGui.pushStyleColor(ImGuiCol.Text, Tints.of(TEXT, 1.0F));
            darkTooltipDepth++;
        }

        // A window without padding, such as a toolbar, would otherwise pass that on, cutting the text off
        Optional<ThemeLook.Padding> padding = ThemeLook.windowPadding();
        padding.ifPresent(value -> ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, value.x(), value.y()));
        ImGui.beginTooltip();
        // The tooltip has taken it, so it can be undone right away
        if (padding.isPresent()) ImGui.popStyleVar();
    }

    public static void end() {
        ImGuiBackend.requireFrame();

        ImGui.endTooltip();

        if (darkTooltipDepth > 0) {
            darkTooltipDepth--;
            ImGui.popStyleColor(2);
        }
    }
}
