package com.macuguita.assembler_core.client.impl.widget;

import java.util.List;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanelTabs;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import net.minecraft.network.chat.Component;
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
    private static final float OPEN_OVERLAP = 3.0F;
    // How much lower the closed tabs are than the open one
    private static final float CLOSED_DROP = 2.0F;
    private static final float ICON_SIZE = 16.0F;
    private static final float ICON_INSET = 3.0F;
    private static final float TEXT_INSET = 5.0F;
    private static final float ICON_TEXT_INSET = 21.0F;
    private static final float OPEN_TEXT_OFFSET = 5.0F;
    private static final float CLOSED_TEXT_OFFSET = 4.0F;

    private static int lastHovered = -1;

    public record TabImpl(Component name, Optional<ImGuiPanelTabs.Icon> icon) implements ImGuiPanelTabs.Tab {}

    private enum State {
        OPEN,
        HOVERED,
        CLOSED
    }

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

        if (count <= 0 || !(width > 0.0F)) return -1;

        x = Math.round(x);
        y = Math.round(y);
        width = Math.round(width);
        float height = HEIGHT * GuiScales.guiPixel();
        int clicked = -1;
        ImGui.setNextWindowPos(x, y - height);
        ImGui.setNextWindowSize(width, height);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0F, 0.0F);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 0.0F);

        if (ImGui.begin("##panel_tabs_" + id, FIXED | flags)) {
            for (int i = 0; i < count; i++) {
                float from = left(x, width, i, count);
                float to = left(x, width, i + 1, count);
                ImGui.setCursorPos(from - x, 0.0F);

                if (ImGui.invisibleButton("##tab" + i, Math.max(1.0F, to - from), height)) {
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

        if (count == 0 || !(width > 0.0F)) return;

        x = Math.round(x);
        y = Math.round(y);
        width = Math.round(width);
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRectFullScreen();

        for (int i = 0; i < count; i++) {
            float from = left(x, width, i, count);
            State state = i == selected ? State.OPEN : i == hovered ? State.HOVERED : State.CLOSED;
            tab(drawList, from, y, left(x, width, i + 1, count) - from, tabs.get(i), state);
        }

        drawList.popClipRect();
    }

    // The open one is one piece with the panel under it, the other ones are lower and darker. All three are sprites
    private static void tab(ImDrawList drawList, float x, float y, float width, ImGuiPanelTabs.Tab tab, State state) {
        if (!(width > 0.0F)) return;

        float unit = GuiScales.guiPixel();
        boolean open = state == State.OPEN;
        float top = y - (open ? HEIGHT : HEIGHT - CLOSED_DROP) * unit;
        float bottom = open ? y + OPEN_OVERLAP * unit : y;
        ResourceLocation sprite = switch (state) {
            case OPEN -> OPEN;
            case HOVERED -> CLOSED_HOVERED;
            case CLOSED -> CLOSED;
        };
        ImGuiSprite.of(ThemeLook.sprite(sprite)).draw(drawList, x, top, width, bottom - top);

        if (width < NAMED_WIDTH * unit) return;

        float textLeft = x + TEXT_INSET * unit;
        Optional<ImGuiPanelTabs.Icon> icon = tab.icon();

        if (icon.isPresent()) {
            // Its picture starts two pixels inside, right under the light edge
            icon.get().draw(drawList, x + ICON_INSET * unit, open ? top + unit : top, ICON_SIZE * unit);
            textLeft = x + ICON_TEXT_INSET * unit;
        }

        float textWidth = x + width - TEXT_INSET * unit - textLeft;

        if (textWidth > 0.0F) {
            // A pixel higher on the closed tabs, which are shorter
            float textOffset = open ? OPEN_TEXT_OFFSET : CLOSED_TEXT_OFFSET;
            ImGuiText.of(tab.name()).withColor(TEXT_COLOR).scrolling(textWidth)
                    .draw(drawList, textLeft, top + textOffset * unit);
        }
    }
}
