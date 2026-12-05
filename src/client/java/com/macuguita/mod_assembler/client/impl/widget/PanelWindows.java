package com.macuguita.mod_assembler.client.impl.widget;

import com.macuguita.mod_assembler.client.api.widget.ImGuiPanel;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import com.macuguita.mod_assembler.client.impl.Tints;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImGuiStyle;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import org.jetbrains.annotations.ApiStatus;

/**
 * ImGui windows with a textured background.
 */
@ApiStatus.Internal
public final class PanelWindows {
    private static final int FLAGS = ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoTitleBar;

    private static final int COLOR_COUNT = 2;
    // Dear ImGui's widgets are lighter on a light panel, so that its dark text stays readable on them
    private static final int[] LIGHT_COLORS = {
            ImGuiCol.FrameBg, 0xA8A8A8, ImGuiCol.FrameBgHovered, 0xB4B4B4, ImGuiCol.FrameBgActive, 0x989898,
            ImGuiCol.Button, 0xA8A8A8, ImGuiCol.ButtonHovered, 0xB4B4B4, ImGuiCol.ButtonActive, 0x989898,
            ImGuiCol.ScrollbarBg, 0xA8A8A8, ImGuiCol.CheckMark, 0x1E1E1E, ImGuiCol.SliderGrab, 0x5A5A5A,
            ImGuiCol.SliderGrabActive, 0x3F3F3F};

    // How many light panels surround what is being submitted
    private static int lightPanels;

    private PanelWindows() {}

    public static void resetFrame() {
        lightPanels = 0;
    }

    static boolean isOnLightPanel() {
        return lightPanels > 0;
    }

    public static boolean begin(ImGuiPanel panel, String name, int flags) {
        ImGuiBackend.requireFrame();

        pushColors(panel);
        boolean visible = ImGui.begin(name, flags | FLAGS);

        if (visible) drawBackground(panel);

        return visible;
    }

    public static void end(ImGuiPanel panel) {
        ImGuiBackend.requireFrame();

        ImGui.end();
        popColors(panel);
    }

    public static boolean beginModal(ImGuiPanel panel, String name) {
        ImGuiBackend.requireFrame();

        ImGui.setNextWindowPos(ImGui.getIO().getDisplaySizeX() / 2.0F, ImGui.getIO().getDisplaySizeY() / 2.0F,
                ImGuiCond.Appearing, 0.5F, 0.5F);
        pushColors(panel);
        boolean open = ImGui.beginPopupModal(name, FLAGS | ImGuiWindowFlags.AlwaysAutoResize);

        if (open) {
            drawBackground(panel);
        } else {
            popColors(panel);
        }

        return open;
    }

    public static void endModal(ImGuiPanel panel) {
        ImGuiBackend.requireFrame();

        ImGui.endPopup();
        popColors(panel);
    }

    private static void pushColors(ImGuiPanel panel) {
        ImGui.pushStyleColor(ImGuiCol.Text, Tints.of(panel.textColor(), 1.0F));
        ImGui.pushStyleColor(ImGuiCol.PopupBg, Tints.of(panel.color(), 1.0F));

        if (panel != ImGuiPanel.LIGHT) return;

        lightPanels++;

        for (int i = 0; i < LIGHT_COLORS.length; i += 2) {
            ImGui.pushStyleColor(LIGHT_COLORS[i], Tints.of(LIGHT_COLORS[i + 1], 1.0F));
        }
    }

    private static void popColors(ImGuiPanel panel) {
        ImGui.popStyleColor(panel == ImGuiPanel.LIGHT ? COLOR_COUNT + LIGHT_COLORS.length / 2 : COLOR_COUNT);

        if (panel == ImGuiPanel.LIGHT && lightPanels > 0) lightPanels--;
    }

    // ImGui has drawn the scrollbar by now, so the background goes around it
    private static void drawBackground(ImGuiPanel panel) {
        float width = ImGui.getWindowWidth();
        float height = ImGui.getWindowHeight();

        if (!(width > 0.0F && height > 0.0F)) return;

        ImDrawList drawList = ImGui.getWindowDrawList();
        float x = ImGui.getWindowPosX();
        float y = ImGui.getWindowPosY();

        if (ImGui.getScrollMaxY() <= 0.0F) {
            drawList.pushClipRectFullScreen();
            panel.draw(drawList, x, y, width, height);
            drawList.popClipRect();
            return;
        }

        ImGuiStyle style = ImGui.getStyle();
        float barRight = x + width - style.getWindowBorderSize();
        float barLeft = barRight - style.getScrollbarSize();
        float barTop = y + style.getWindowBorderSize();
        float barBottom = y + height - style.getWindowBorderSize();
        float farX = ImGui.getIO().getDisplaySizeX();
        float farY = ImGui.getIO().getDisplaySizeY();

        // Left of the scrollbar, right of it, above it and below it
        drawClipped(panel, drawList, 0.0F, 0.0F, barLeft, farY);
        drawClipped(panel, drawList, barRight, 0.0F, farX, farY);
        drawClipped(panel, drawList, barLeft, 0.0F, barRight, barTop);
        drawClipped(panel, drawList, barLeft, barBottom, barRight, farY);
    }

    private static void drawClipped(ImGuiPanel panel, ImDrawList drawList, float left, float top, float right,
            float bottom) {
        if (right <= left || bottom <= top) return;

        drawList.pushClipRect(left, top, right, bottom, false);
        panel.draw(drawList, ImGui.getWindowPosX(), ImGui.getWindowPosY(), ImGui.getWindowWidth(),
                ImGui.getWindowHeight());
        drawList.popClipRect();
    }
}
