package com.macuguita.assembler_core.client.api.widget;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.widget.PanelTabs;
import com.macuguita.imgui.ImDrawList;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * Tabs that stick out above the top edge of a panel and switch what the panel shows. The open tab is drawn in one
 * piece with the panel under it; the others are lower and darker. Tabs share the width of the panel equally.
 *
 * <p>The tabs are outside of the panel's window, so they take two calls a frame: {@link #buttons} before the
 * panel's window begins, for the clicks, and {@link #draw} right after it begins, so the tabs are drawn in front of
 * its edge. Leave {@link #HEIGHT} GUI units free above the panel for them.
 *
 * <p>Usage:
 * <pre>
 * keep one in a field: ImGuiPanelTabs tabs = new ImGuiPanelTabs("settings")
 * every frame:
 *     y = top + ImGuiPanelTabs.HEIGHT * guiPixel
 *     if tabs.buttons(x, y, width, 2, 0): scroll.reset()
 *     ImGui.setNextWindowPos(x, y); ImGui.setNextWindowSize(width, height)
 *     if ImGuiPanel.LIGHT.begin("##panel", flags):
 *         tabs.draw(x, y, width, List.of(
 *                 ImGuiPanelTabs.tab(Component.literal("Text"), ImGuiPanelTabs.icon(textIcon)),
 *                 ImGuiPanelTabs.tab(Component.literal("Image"), ImGuiPanelTabs.icon(imageIcon))))
 *         if tabs.selected() == 0: text settings, else: image settings
 *     end the panel
 * </pre>
 *
 * <p>Instances keep which tab is open and which is under the mouse. They must only be used on the render thread.
 */
public final class ImGuiPanelTabs {
    /** How far the tabs stick out above the panel, in GUI units. */
    public static final float HEIGHT = PanelTabs.HEIGHT;
    /** The color of the names on the tabs, as 0xRRGGBB. */
    public static final int TEXT_COLOR = PanelTabs.TEXT_COLOR;

    /**
     * Draws the picture on a tab.
     */
    @FunctionalInterface
    public interface Icon {
        /**
         * Draws the picture in a square of 16 GUI units.
         *
         * @param drawList where to draw
         * @param x the left of the square, in ImGui pixels
         * @param y the top of the square, in ImGui pixels
         * @param size the side of the square, in ImGui pixels
         */
        void draw(ImDrawList drawList, float x, float y, float size);
    }

    /**
     * One tab.
     */
    @ApiStatus.NonExtendable
    public interface Tab {
        /**
         * The name shown on the tab, which scrolls when the tab is too narrow.
         *
         * @return the name
         */
        @Contract(pure = true)
        Component name();

        /**
         * The picture shown on the tab, if any.
         *
         * @return the picture, or empty for none
         */
        @Contract(pure = true)
        Optional<Icon> icon();
    }

    private final String id;
    private int selected;
    private int hovered = -1;

    /**
     * Makes tabs with the first one open.
     *
     * @param id tells the window of their buttons apart from those of other tabs on the screen
     */
    public ImGuiPanelTabs(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    /**
     * Describes a tab without a picture.
     *
     * @param name the name on it
     * @return the tab
     */
    @Contract(value = "_ -> new", pure = true)
    public static Tab tab(Component name) {
        return tab(name, null);
    }

    /**
     * Describes a tab.
     *
     * @param name the name on it
     * @param icon its picture, or {@code null} for none
     * @return the tab
     */
    @Contract(value = "_, _ -> new", pure = true)
    public static Tab tab(Component name, @Nullable Icon icon) {
        Objects.requireNonNull(name, "name");

        return new PanelTabs.TabImpl(name, Optional.ofNullable(icon));
    }

    /**
     * A picture of an icon of the library, in the color of the names on the tabs, as icons of the library are white.
     *
     * @param icon the icon
     * @return the picture
     */
    @Contract(value = "_ -> new", pure = true)
    public static Icon icon(ImGuiIcon icon) {
        Objects.requireNonNull(icon, "icon");

        return (drawList, x, y, size) -> ImGuiSprite.of(icon.sprite())
                .withColor(TEXT_COLOR)
                .draw(drawList, x, y, size, size);
    }

    /**
     * Which tab is open.
     *
     * @return its index, from 0
     */
    @Contract(pure = true)
    public int selected() {
        return selected;
    }

    /**
     * Opens a tab, without a sound.
     *
     * @param index its index, from 0
     */
    public void select(int index) {
        selected = Math.max(0, index);
    }

    /**
     * Makes the tabs clickable, in a window of their own above the panel. Call it every frame before the panel's
     * window begins.
     *
     * @param x the left of the panel, in ImGui pixels
     * @param y the top of the panel, in ImGui pixels
     * @param width the width of the panel, in ImGui pixels
     * @param count how many tabs there are
     * @param flags more window flags, such as {@code ImGuiWindowFlags.NoInputs} while the panel moves
     * @return whether another tab was opened by a click in this frame
     * @throws IllegalArgumentException if a coordinate or width is not finite, or {@code count} is negative
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public boolean buttons(float x, float y, float width, int count, int flags) {
        Checks.requireFinite(x, "x");
        Checks.requireFinite(y, "y");
        Checks.requireFinite(width, "Width");

        if (count < 0) throw new IllegalArgumentException("Tab count must not be negative: " + count);

        ImGuiBackend.requireFrame();

        if (selected >= count) selected = Math.max(0, count - 1);

        int clicked = PanelTabs.buttons(id, x, y, width, count, flags);
        hovered = PanelTabs.lastHovered();

        if (clicked < 0 || clicked == selected) return false;

        selected = clicked;

        return true;
    }

    /**
     * Draws the tabs. Call it every frame right after the panel's window begins.
     *
     * @param x the left of the panel, in ImGui pixels
     * @param y the top of the panel, in ImGui pixels
     * @param width the width of the panel, in ImGui pixels
     * @param tabs the tabs, as many as given to {@link #buttons}
     * @throws IllegalArgumentException if a coordinate or width is not finite
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public void draw(float x, float y, float width, List<Tab> tabs) {
        Objects.requireNonNull(tabs, "tabs");
        Checks.requireFinite(x, "x");
        Checks.requireFinite(y, "y");
        Checks.requireFinite(width, "Width");
        ImGuiBackend.requireFrame();

        PanelTabs.draw(x, y, width, tabs, selected, hovered);
    }
}
