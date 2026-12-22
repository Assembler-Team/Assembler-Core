package com.macuguita.assembler_core.client.impl.widget;

import java.util.Optional;

import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import org.jetbrains.annotations.ApiStatus;

/**
 * Tooltips that look as Minecraft's own, whatever the theme: a dark box with a purple frame and white text, so that
 * colored names stay readable.
 */
@ApiStatus.Internal
public final class Tooltips {
    // Minecraft's TooltipRenderUtil colors
    private static final int BACKGROUND = Tints.of(0x100010, 0xF0 / 255.0F);
    private static final int BORDER_TOP = Tints.of(0x5000FF, 0x50 / 255.0F);
    private static final int BORDER_BOTTOM = Tints.of(0x28007F, 0x50 / 255.0F);
    private static final int TEXT = Tints.of(Tints.WHITE, 1.0F);
    // The text sits this many GUI pixels inside the outer edge of the box
    private static final float TEXT_INSET = 4.0F;

    private static float paddingX;
    private static float paddingY;

    private Tooltips() {}

    public static void begin() {
        ImGuiBackend.requireFrame();

        // The box is drawn here instead of by Dear ImGui
        ImGui.pushStyleColor(ImGuiCol.PopupBg, 0);
        ImGui.pushStyleColor(ImGuiCol.Border, 0);
        ImGui.pushStyleColor(ImGuiCol.BorderShadow, 0);
        ImGui.pushStyleColor(ImGuiCol.Text, TEXT);

        // A window without padding, such as a toolbar, would otherwise pass that on, cutting the text off
        Optional<ThemeLook.Padding> padding = ThemeLook.windowPadding();
        padding.ifPresent(value -> ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, value.x(), value.y()));
        paddingX = ImGui.getStyle().getWindowPaddingX();
        paddingY = ImGui.getStyle().getWindowPaddingY();
        ImGui.beginTooltip();
        // The tooltip has taken it, so it can be undone right away
        if (padding.isPresent()) ImGui.popStyleVar();

        // The content goes on the upper channel, so the box can go under it once its size is known
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.channelsSplit(2);
        drawList.channelsSetCurrent(1);
    }

    public static void end() {
        ImGuiBackend.requireFrame();

        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.channelsSetCurrent(0);
        drawBox(drawList);
        drawList.channelsMerge();

        ImGui.endTooltip();
        ImGui.popStyleColor(4);
    }

    private static void drawBox(ImDrawList drawList) {
        float u = GuiScales.guiPixel();
        float insetX = Math.max(0.0F, paddingX - TEXT_INSET * u);
        float insetY = Math.max(0.0F, paddingY - TEXT_INSET * u);
        float x0 = ImGui.getWindowPosX() + insetX;
        float y0 = ImGui.getWindowPosY() + insetY;
        float x1 = ImGui.getWindowPosX() + ImGui.getWindowWidth() - insetX;
        float y1 = ImGui.getWindowPosY() + ImGui.getWindowHeight() - insetY;
        if (x1 - x0 <= 2.0F * u || y1 - y0 <= 2.0F * u) return;

        // The background, its corners cut off
        drawList.addRectFilled(x0 + u, y0 + u, x1 - u, y1 - u, BACKGROUND);
        drawList.addRectFilled(x0 + u, y0, x1 - u, y0 + u, BACKGROUND);
        drawList.addRectFilled(x0 + u, y1 - u, x1 - u, y1, BACKGROUND);
        drawList.addRectFilled(x0, y0 + u, x0 + u, y1 - u, BACKGROUND);
        drawList.addRectFilled(x1 - u, y0 + u, x1, y1 - u, BACKGROUND);

        // The frame, one pixel inside the edge, fading downwards
        float left = x0 + u;
        float top = y0 + u;
        float right = x1 - u;
        float bottom = y1 - u;
        drawList.addRectFilled(left, top, right, top + u, BORDER_TOP);
        drawList.addRectFilled(left, bottom - u, right, bottom, BORDER_BOTTOM);
        drawList.addRectFilledMultiColor(left, top + u, left + u, bottom - u,
                BORDER_TOP, BORDER_TOP, BORDER_BOTTOM, BORDER_BOTTOM);
        drawList.addRectFilledMultiColor(right - u, top + u, right, bottom - u,
                BORDER_TOP, BORDER_TOP, BORDER_BOTTOM, BORDER_BOTTOM);
    }
}
