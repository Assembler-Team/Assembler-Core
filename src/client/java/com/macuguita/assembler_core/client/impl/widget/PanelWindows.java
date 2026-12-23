package com.macuguita.assembler_core.client.impl.widget;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import org.jetbrains.annotations.ApiStatus;

/**
 * ImGui windows with a textured background.
 */
@ApiStatus.Internal
public final class PanelWindows {
    private static final int FLAGS = ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoTitleBar;

    // What each surrounding panel has pushed
    private static final Deque<Pushed> PUSHED = new ArrayDeque<>();

    private record Pushed(int colors) {}

    private PanelWindows() {}

    public static void resetFrame() {
        PUSHED.clear();
    }

    public static boolean begin(ImGuiPanel panel, String name, int flags) {
        ImGuiBackend.requireFrame();

        pushColors(panel);
        int scrolling = Scrollbars.hide(name, flags | FLAGS);
        boolean visible = ImGui.begin(name, scrolling);
        Scrollbars.unhide();

        if (visible) {
            drawBackground(panel);
            Scrollbars.draw();
        }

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
        int scrolling = Scrollbars.hide(name, FLAGS | ImGuiWindowFlags.AlwaysAutoResize);
        boolean open = ImGui.beginPopupModal(name, scrolling);
        Scrollbars.unhide();

        if (open) {
            drawBackground(panel);
            Scrollbars.draw();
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

        PUSHED.push(new Pushed(count));
    }

    private static void popColors() {
        Pushed pushed = PUSHED.pop();
        ImGui.popStyleColor(pushed.colors());
    }

    // Under the window's contents; its scrollbar is drawn over it afterwards (Scrollbars)
    private static void drawBackground(ImGuiPanel panel) {
        float width = ImGui.getWindowWidth();
        float height = ImGui.getWindowHeight();

        if (!(width > 0.0F && height > 0.0F)) return;

        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRectFullScreen();
        panel.draw(drawList, ImGui.getWindowPosX(), ImGui.getWindowPosY(), width, height);
        drawList.popClipRect();
    }
}
