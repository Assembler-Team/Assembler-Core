package com.macuguita.assembler_core.client.impl.widget;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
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

    // How many panels with dark text, which are light ones, surround what is being submitted
    private static int lightPanels;

    // What each surrounding panel has pushed
    private static final Deque<Pushed> PUSHED = new ArrayDeque<>();

    private record Pushed(int colors, boolean darkText) {}

    private PanelWindows() {}

    public static void resetFrame() {
        lightPanels = 0;
        PUSHED.clear();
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

    public static void end() {
        ImGuiBackend.requireFrame();

        ImGui.end();
        popColors();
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
            popColors();
        }

        return open;
    }

    public static void endModal() {
        ImGuiBackend.requireFrame();

        ImGui.endPopup();
        popColors();
    }

    private static void pushColors(ImGuiPanel panel) {
        Optional<ThemeLook.Inks> inks = ThemeLook.inks(panel.sprite());
        int text = inks.map(ThemeLook.Inks::first).orElse(panel.textColor());
        int popup = inks.map(ThemeLook.Inks::second).orElse(panel.color());
        ImGui.pushStyleColor(ImGuiCol.Text, Tints.of(text, 1.0F));
        ImGui.pushStyleColor(ImGuiCol.PopupBg, Tints.of(popup, 1.0F));
        Map<Integer, Integer> own = ThemeLook.current().panelColors().getOrDefault(panel.sprite(), Map.of());
        own.forEach((index, rgb) -> ImGui.pushStyleColor(index, Tints.of(rgb, 1.0F)));
        int count = 2 + own.size();

        boolean darkText = isDark(text);
        if (darkText) lightPanels++;

        PUSHED.push(new Pushed(count, darkText));
    }

    private static void popColors() {
        Pushed pushed = PUSHED.pop();
        ImGui.popStyleColor(pushed.colors());

        if (pushed.darkText() && lightPanels > 0) lightPanels--;
    }

    private static boolean isDark(int rgb) {
        return 0.299F * (rgb >> 16 & 0xFF) + 0.587F * (rgb >> 8 & 0xFF) + 0.114F * (rgb & 0xFF) < 128.0F;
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
