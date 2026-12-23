package com.macuguita.assembler_core.client.impl.widget;

import java.util.List;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanelTabs;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * The buttons and the drawing of {@link ImGuiPanelTabs}, which came from Quest Assembler's settings panel.
 */
@ApiStatus.Internal
public final class PanelTabs {
    public static final float HEIGHT = 15;
    public static final int TEXT_COLOR = 0x3F3F3F;
    // Below this width a tab shows neither picture nor name
    private static final float NAMED_WIDTH = 40;
    private static final int FIXED = ImGuiWindowFlags.NoTitleBar | ImGuiWindowFlags.NoResize | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoCollapse | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoScrollbar
            | ImGuiWindowFlags.NoScrollWithMouse | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoFocusOnAppearing
            | ImGuiWindowFlags.NoNav;

    // The open tab, which also covers the light edge of the panel under it, 3 GUI units down
    private static final ResourceLocation OPEN = Skin.sprite("tab");
    private static final ResourceLocation CLOSED = Skin.sprite("tab_unselected");
    private static final ResourceLocation CLOSED_HOVERED = Skin.sprite("tab_unselected_highlighted");
    private static final float OPEN_OVERLAP = 3;
    // How much lower the closed tabs are than the open one
    private static final float CLOSED_DROP = 2;

    private static int lastHovered = -1;

    private PanelTabs() {}

    // Down to a whole GUI pixel, so pixel art stays sharp
    private static float snap(float position) {
        float unit = GuiScales.guiPixel();
        return (float) Math.floor(position / unit + 0.001F) * unit;
    }

    // The left of a tab; the one after the last is the right of the panel
    private static float left(float x, float width, int index, int count) {
        return index >= count ? x + width : x + snap(width * index / count);
    }

    // Gives the index of the clicked tab, or -1. In a window of their own, as they are outside of the panel
    public static int buttons(String id, float x, float y, float width, int count, int flags) {
        lastHovered = -1;
        if (count <= 0) return -1;
        x = Math.round(x);
        y = Math.round(y);
        width = Math.round(width);
        float height = HEIGHT * GuiScales.guiPixel();
        int clicked = -1;
        ImGui.setNextWindowPos(x, y - height);
        ImGui.setNextWindowSize(width, height);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0);
        if (ImGui.begin("##panel_tabs_" + id, FIXED | flags)) {
            for (int i = 0; i < count; i++) {
                float from = left(x, width, i, count);
                float to = left(x, width, i + 1, count);
                ImGui.setCursorPos(from - x, 0);
                if (ImGui.invisibleButton("##tab" + i, Math.max(1, to - from), height)) {
                    clicked = i;
                    ClickSounds.play(ThemeLook.ANY_WIDGET);
                }
                if (ImGui.isItemHovered()) lastHovered = i;
            }
        }
        ImGui.end();
        ImGui.popStyleVar(2);
        return clicked;
    }

    public static int lastHovered() {
        return lastHovered;
    }

    // Inside the panel's window, to be in front of its edge
    public static void draw(float x, float y, float width, List<ImGuiPanelTabs.Tab> tabs, int selected, int hovered) {
        int count = tabs.size();
        if (count == 0) return;
        x = Math.round(x);
        y = Math.round(y);
        width = Math.round(width);
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRectFullScreen();
        for (int i = 0; i < count; i++) {
            float from = left(x, width, i, count);
            tab(drawList, from, y, left(x, width, i + 1, count) - from, tabs.get(i), i == selected, i == hovered);
        }
        drawList.popClipRect();
    }

    // The open one is one piece with the panel under it, the other ones are lower and darker. All three are sprites
    private static void tab(ImDrawList drawList, float x, float y, float width, ImGuiPanelTabs.Tab tab, boolean open, boolean hovered) {
        float unit = GuiScales.guiPixel();
        float top = y - (open ? HEIGHT : HEIGHT - CLOSED_DROP) * unit;
        float bottom = open ? y + OPEN_OVERLAP * unit : y;
        ResourceLocation sprite = open ? OPEN : hovered ? CLOSED_HOVERED : CLOSED;
        ImGuiSprite.of(ThemeLook.sprite(sprite)).draw(drawList, x, top, width, bottom - top);
        if (width < NAMED_WIDTH * unit) return;
        float textLeft = x + 5 * unit;
        if (tab.icon() != null) {
            // its picture starts two pixels inside, right under the light edge
            tab.icon().draw(drawList, x + 3 * unit, open ? top + unit : top, 16 * unit);
            textLeft = x + 21 * unit;
        }
        float textWidth = x + width - 5 * unit - textLeft;
        if (textWidth > 0) {
            // A pixel higher on the closed tabs, which are shorter
            ImGuiText.of(tab.name()).withColor(TEXT_COLOR).scrolling(textWidth)
                    .draw(drawList, textLeft, top + (open ? 5 : 4) * unit);
        }
    }
}
