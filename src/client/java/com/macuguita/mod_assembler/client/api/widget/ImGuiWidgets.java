package com.macuguita.mod_assembler.client.api.widget;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import com.macuguita.mod_assembler.client.api.render.ImGuiSprite;
import com.macuguita.mod_assembler.client.api.theme.ImGuiFont;
import com.macuguita.mod_assembler.client.impl.widget.TexturedWidgets;
import imgui.ImDrawList;
import imgui.type.ImBoolean;
import imgui.type.ImInt;
import imgui.type.ImString;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Textured widgets of the Assembler look, used like Dear ImGui's own. Text buttons are {@link ImGuiButton} and
 * windows {@link ImGuiPanel}.
 *
 * <p>Usage:
 * <pre>
 * keep the values in fields: ImBoolean sound, ImString name, ImInt mode
 * every frame, inside a window:
 *     ImGuiWidgets.title(Component.literal("Settings"))
 *     ImGuiWidgets.toggle(Component.literal("Sound"), sound)
 *     ImGuiWidgets.textField("name", "Name...", name)
 *     ImGuiWidgets.choice(Component.literal("Mode"), List.of(modes), mode, Mode::title)
 *     if ImGuiWidgets.iconButton(ImGuiIcon.CLOSE, Component.literal("Close")):
 *         close()
 * </pre>
 *
 * <p>Between {@code ImGui.beginDisabled()} and {@code ImGui.endDisabled()} they cannot be used. Labels without a color
 * of their own take the style's text color, except on buttons. Render thread only, inside an ImGui frame: every method
 * throws {@link IllegalStateException} outside one.
 */
public final class ImGuiWidgets {
    private ImGuiWidgets() {}

    /**
     * Submits a line of text in Minecraft's own font.
     *
     * @param text the text
     */
    public static void label(Component text) {
        Objects.requireNonNull(text, "text");

        TexturedWidgets.label(text);
    }

    /**
     * Submits a title: one and a half times the size of a label, in the font {@code mod_assembler:title}. That font is
     * Minecraft Ten, with Minecraft's default font for the characters it lacks; a mod or resource pack can define it
     * otherwise, in {@code assets/mod_assembler/font/title.json}. A text with a font of its own keeps it.
     *
     * @param text the title
     */
    public static void title(Component text) {
        Objects.requireNonNull(text, "text");

        TexturedWidgets.title(text);
    }

    /**
     * Submits a separator with a heading, for a part of a window: the text in bold at the size of a label, followed by
     * a line to the right edge.
     *
     * @param text the heading
     */
    public static void section(Component text) {
        Objects.requireNonNull(text, "text");

        TexturedWidgets.section(text);
    }

    /**
     * Submits a faint line across the window, one GUI unit thick, to set apart entries of a list.
     */
    public static void separator() {
        TexturedWidgets.separator();
    }

    /**
     * Submits a square button showing a picture, 16 GUI units on each side, in {@link ImGuiButtonStyle#ICON}. Its name
     * shows as a tooltip.
     *
     * @param icon the picture
     * @param name what the button does
     * @return whether it was clicked
     */
    public static boolean iconButton(ImGuiIcon icon, Component name) {
        return iconButton(icon, ImGuiButtonStyle.ICON, name);
    }

    /**
     * Like {@link #iconButton(ImGuiIcon, Component)} with another button behind the picture.
     *
     * @param icon the picture
     * @param style the button behind it
     * @param name what the button does
     * @return whether it was clicked
     */
    public static boolean iconButton(ImGuiIcon icon, ImGuiButtonStyle style, Component name) {
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(name, "name");

        return TexturedWidgets.iconButton(icon.sprite(), style, name);
    }

    /**
     * Like {@link #iconButton(ImGuiIcon, Component)} with the sprite of the picture given directly.
     *
     * @param sprite the GUI sprite of the picture
     * @param name what the button does
     * @return whether it was clicked
     */
    public static boolean iconButton(ResourceLocation sprite, Component name) {
        return iconButton(ImGuiIcon.of(sprite), name);
    }

    /**
     * Submits a row with a name at the left and a switch at the right, filling the width. Clicking anywhere on it flips
     * the switch.
     *
     * @param name the name of the setting
     * @param value the setting, flipped on a click
     * @return whether it was flipped
     */
    public static boolean toggle(Component name, ImBoolean value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");

        return TexturedWidgets.toggle(name, value);
    }

    /**
     * Submits a button that goes through a list of values: to the next one on a click, to the previous one on a click
     * with Shift held. It fills the width and shows "name: value", or only the value if the name is empty.
     *
     * @param <T> the type of the values
     * @param name the name of the setting
     * @param values the values to go through, not empty
     * @param index the position of the chosen value; positions outside the list wrap around
     * @param title how to name a value
     * @return whether the choice changed
     * @throws IllegalArgumentException if there are no values
     */
    public static <T> boolean choice(Component name, List<T> values, ImInt index,
            Function<? super T, Component> title) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(index, "index");
        Objects.requireNonNull(title, "title");

        if (values.isEmpty()) {
            throw new IllegalArgumentException("A choice needs at least one value");
        }

        return TexturedWidgets.choice(name, values, index, title);
    }

    /**
     * Submits a one line text field. Its width is that of Dear ImGui's inputs, set with
     * {@code ImGui.setNextItemWidth}. What is typed shows in ImGui's current font; push
     * {@link ImGuiFont#minecraft()} for Minecraft's.
     *
     * @param id the ImGui identifier of the field
     * @param value the text being edited
     * @return whether the text changed
     */
    public static boolean textField(String id, ImString value) {
        return textField(id, "", value);
    }

    /**
     * Like {@link #textField(String, ImString)}, with a hint shown while the field is empty.
     *
     * @param id the ImGui identifier of the field
     * @param hint what to type
     * @param value the text being edited
     * @return whether the text changed
     */
    public static boolean textField(String id, String hint, ImString value) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(hint, "hint");
        Objects.requireNonNull(value, "value");

        return TexturedWidgets.textField(id, hint, value);
    }

    /**
     * Submits a text field of several lines. Like Dear ImGui's, it scrolls but does not wrap long lines.
     *
     * @param id the ImGui identifier of the field
     * @param value the text being edited
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @return whether the text changed
     * @throws IllegalArgumentException if the width or height is not positive
     */
    public static boolean textArea(String id, ImString value, float width, float height) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(value, "value");

        return TexturedWidgets.textArea(id, value, width, height);
    }

    /**
     * Submits an inventory slot, 18 GUI units on each side, showing an item and its tooltip.
     *
     * @param id the ImGui identifier of the slot
     * @param stack what is in the slot, which may be empty
     * @return whether it was clicked
     */
    public static boolean itemSlot(String id, ItemStack stack) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(stack, "stack");

        return TexturedWidgets.itemSlot(id, stack);
    }

    /**
     * Adds a GUI sprite to a draw list with the drop shadow of the Assembler look under it. Of the textured widgets,
     * only panels have one; this gives it to other things that stand on the background.
     *
     * @param drawList the draw list to add to
     * @param sprite the sprite
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if the width or height is not positive
     */
    public static void drawShadowed(ImDrawList drawList, ImGuiSprite sprite, float x, float y, float width,
            float height) {
        Objects.requireNonNull(drawList, "drawList");
        Objects.requireNonNull(sprite, "sprite");

        TexturedWidgets.drawShadowed(drawList, sprite, x, y, width, height);
    }
}
