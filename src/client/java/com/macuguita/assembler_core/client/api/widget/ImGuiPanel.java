package com.macuguita.assembler_core.client.api.widget;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.assembler_core.client.impl.widget.PanelWindows;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.imgui.ImDrawList;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * A textured background under an ImGui window, a modal popup or any area. The library has two, and mods make their own
 * with {@link #of}.
 *
 * <p>Usage:
 * <pre>
 * a window:
 *     if ImGuiPanel.LIGHT.begin("Settings", ImGuiWindowFlags.AlwaysAutoResize):
 *         submit widgets
 *     ImGuiPanel.LIGHT.end()
 * a question over a dark layer:
 *     if the question should appear: ImGui.openPopup("Delete?")
 *     if ImGuiPanel.MENU.beginModal("Delete?"):
 *         ImGuiWidgets.label(question)
 *         if ImGuiButton.of(yes).withStyle(DANGER).submit(): delete(); ImGui.closeCurrentPopup()
 *         ImGuiPanel.MENU.endModal()
 * </pre>
 *
 * <p>Panel windows have no title bar and are moved by dragging their background; use {@link ImGuiWidgets#title} for a
 * heading. The corner grip of a resizable one is not visible. Text, popups and, on the light panel, ImGui widgets
 * inside take colors to match. Render thread only, inside an ImGui frame.
 */
public final class ImGuiPanel {
    /** Dark, with white text, for menus and questions. */
    public static final ImGuiPanel MENU = of(Skin.sprite("menu"), 0xFFFFFF, 0x464646);
    /** Light, with dark text, for settings. */
    public static final ImGuiPanel LIGHT = of(Skin.sprite("panel"), 0x3F3F3F, 0xC6C6C6);

    private final ResourceLocation sprite;
    private final int textColor;
    private final int color;

    private ImGuiPanel(ResourceLocation sprite, int textColor, int color) {
        this.sprite = sprite;
        this.textColor = textColor;
        this.color = color;
    }

    /**
     * Describes a panel of your own.
     *
     * @param sprite the GUI sprite of the background
     * @param textColor the color of text on it, as {@code 0xRRGGBB}
     * @param color the flat color closest to it, which popups opened from it take
     * @return the panel
     */
    @Contract(value = "_, _, _ -> new", pure = true)
    public static ImGuiPanel of(ResourceLocation sprite, int textColor, int color) {
        return new ImGuiPanel(Objects.requireNonNull(sprite, "sprite"), textColor & 0xFFFFFF, color & 0xFFFFFF);
    }

    /**
     * The GUI sprite of the background, unless a theme replaces it.
     *
     * @return the sprite's identifier
     */
    @Contract(pure = true)
    public ResourceLocation sprite() {
        return sprite;
    }

    /**
     * The color text has on this panel.
     *
     * @return the color as {@code 0xRRGGBB}
     */
    @Contract(pure = true)
    public int textColor() {
        return textColor;
    }

    /**
     * The flat color closest to this panel, which popups opened from it take, such as the list of a combo box.
     *
     * @return the color as {@code 0xRRGGBB}
     */
    @Contract(pure = true)
    public int color() {
        return color;
    }

    /**
     * Begins a window with this background. Call {@link #end()} whatever this returns, like with {@code ImGui.begin}.
     *
     * @param name the ImGui name of the window
     * @param flags {@code ImGuiWindowFlags}, or 0
     * @return whether the window's contents are visible
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public boolean begin(String name, int flags) {
        Objects.requireNonNull(name, "name");

        return PanelWindows.begin(this, name, flags);
    }

    /**
     * Ends a window begun with {@link #begin}.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public void end() {
        PanelWindows.end();
    }

    /**
     * Begins a modal popup with this background, centered and sized to its contents, if it was opened with
     * {@code ImGui.openPopup} under the same name. Call {@link #endModal()} only if this returns {@code true}.
     *
     * @param name the ImGui name of the popup
     * @return whether the popup is open
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public boolean beginModal(String name) {
        Objects.requireNonNull(name, "name");

        return PanelWindows.beginModal(this, name);
    }

    /**
     * Ends a popup for which {@link #beginModal} returned {@code true}.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public void endModal() {
        PanelWindows.endModal();
    }

    /**
     * Adds the background with its drop shadow to a draw list.
     *
     * @param drawList the draw list to add to
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if the width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(mutates = "param1")
    public void draw(ImDrawList drawList, float x, float y, float width, float height) {
        ImGuiWidgets.drawShadowed(drawList, ImGuiSprite.of(ThemeLook.sprite(sprite)), x, y, width, height);
    }

    @Contract(value = "null -> false", pure = true)
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ImGuiPanel panel && panel.sprite.equals(sprite) && panel.textColor == textColor
                && panel.color == color;
    }

    @Contract(pure = true)
    @Override
    public int hashCode() {
        return Objects.hash(sprite, textColor, color);
    }

    @Contract(pure = true)
    @Override
    public String toString() {
        return "ImGuiPanel[" + sprite + "]";
    }
}
