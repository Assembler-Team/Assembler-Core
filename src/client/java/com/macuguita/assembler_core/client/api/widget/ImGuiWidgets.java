package com.macuguita.assembler_core.client.api.widget;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.widget.Scrollbars;
import com.macuguita.assembler_core.client.impl.widget.TexturedWidgets;
import com.macuguita.assembler_core.client.impl.widget.Tooltips;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.type.ImBoolean;
import com.macuguita.imgui.type.ImFloat;
import com.macuguita.imgui.type.ImInt;
import com.macuguita.imgui.type.ImString;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Contract;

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
 *     if ImGuiWidgets.beginDropdown("action", Component.literal("Actions")):
 *         if ImGuiWidgets.dropdownOption(Component.literal("Manage Shops")): manage()
 *         ImGuiWidgets.endDropdown()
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
     * Submits a title: one and a half times the size of a label, in the font {@code assembler_core:title}. That font is
     * Minecraft Ten, with Minecraft's default font for the characters it lacks; a mod or resource pack can define it
     * otherwise, in {@code assets/assembler_core/font/title.json}. A text with a font of its own keeps it.
     *
     * @param text the title
     */
    public static void title(Component text) {
        Objects.requireNonNull(text, "text");

        TexturedWidgets.title(text);
    }

    /**
     * Like {@link #title(Component)}, clipped to {@code maxWidth} and scrolling smoothly back and forth when the title
     * is wider.
     *
     * @param text     the title
     * @param maxWidth the maximum visible width in ImGui coordinates
     * @throws IllegalArgumentException if {@code maxWidth} is not positive
     */
    public static void title(Component text, float maxWidth) {
        Objects.requireNonNull(text, "text");

        TexturedWidgets.title(text, maxWidth);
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
     * Submits a collapsible section heading with a fold arrow: clicking toggles {@code open}.
     *
     * @param text the heading
     * @param open whether the section is currently expanded; flipped on a click
     * @return whether the section is open
     */
    @Contract(mutates = "param2")
    public static boolean section(Component text, ImBoolean open) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(open, "open");

        return TexturedWidgets.section(text, open);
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
    @Contract(mutates = "param2")
    public static boolean toggle(Component name, ImBoolean value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");

        return TexturedWidgets.toggle(name, value);
    }

    /**
     * Submits a slider: a clickable value box that accepts typed numbers, followed by a pixel art track with a handle
     * dragged along it, and the setting's name at its right when non-empty. Its width (box plus track) is that of Dear
     * ImGui's inputs, set with {@code ImGui.setNextItemWidth}.
     *
     * @param name the name of the setting, which also identifies the slider
     * @param value the setting, kept between {@code min} and {@code max}
     * @param min the value at the left end
     * @param max the value at the right end
     * @param format how the value is shown, as for {@link String#format}, such as {@code "%.2f"}
     * @return whether the value changed
     * @throws IllegalArgumentException if {@code min} or {@code max} is not finite or {@code min > max}
     */
    @Contract(mutates = "param2")
    public static boolean slider(Component name, ImFloat value, float min, float max, String format) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(format, "format");
        requireRange(min, max);

        return TexturedWidgets.slider("slider_" + name.getString(), name, value, min, max, format);
    }

    /**
     * Submits a slider without a name, as {@link #slider(Component, ImFloat, float, float, String)}. It fits in the
     * width of Dear ImGui's inputs, so {@code ImGui.setNextItemWidth(-1)} fills the row.
     *
     * @param id the ImGui identifier of the slider
     * @param value the setting, kept between {@code min} and {@code max}
     * @param min the value at the left end
     * @param max the value at the right end
     * @param format how the value is shown, as for {@link String#format}, such as {@code "%.2f"}
     * @return whether the value changed
     * @throws IllegalArgumentException if {@code min} or {@code max} is not finite or {@code min > max}
     */
    @Contract(mutates = "param2")
    public static boolean slider(String id, ImFloat value, float min, float max, String format) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(format, "format");
        requireRange(min, max);

        return TexturedWidgets.slider(id, null, value, min, max, format);
    }

    /**
     * Submits a slider of whole numbers, as {@link #slider(Component, ImFloat, float, float, String)}.
     *
     * @param name the name of the setting, which also identifies the slider
     * @param value the setting, kept between {@code min} and {@code max}
     * @param min the value at the left end
     * @param max the value at the right end
     * @return whether the value changed
     * @throws IllegalArgumentException if {@code min > max}
     */
    @Contract(mutates = "param2")
    public static boolean slider(Component name, ImInt value, int min, int max) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        requireRange(min, max);

        return TexturedWidgets.slider("slider_" + name.getString(), name, value, min, max);
    }

    /**
     * Submits a slider of whole numbers without a name, as {@link #slider(String, ImFloat, float, float, String)}.
     *
     * @param id the ImGui identifier of the slider
     * @param value the setting, kept between {@code min} and {@code max}
     * @param min the value at the left end
     * @param max the value at the right end
     * @return whether the value changed
     * @throws IllegalArgumentException if {@code min > max}
     */
    @Contract(mutates = "param2")
    public static boolean slider(String id, ImInt value, int min, int max) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(value, "value");
        requireRange(min, max);

        return TexturedWidgets.slider(id, null, value, min, max);
    }

    private static void requireRange(float min, float max) {
        Checks.requireFinite(min, "Minimum");
        Checks.requireFinite(max, "Maximum");

        if (min > max) throw new IllegalArgumentException("Minimum " + min + " must not exceed maximum " + max);
    }

    private static void requireRange(int min, int max) {
        if (min > max) throw new IllegalArgumentException("Minimum " + min + " must not exceed maximum " + max);
    }

    /**
     * Draws the switch of a {@linkplain #toggle toggle}, 22 by 12 GUI units, for a row laid out by the caller. When
     * {@code on} changes, the knob slides across and changes color over a moment; give the same identifier every frame,
     * such as {@code ImGui.getID} of the row's button.
     *
     * @param drawList the draw list to add to
     * @param id what identifies the switch from one frame to the next
     * @param on whether it is on
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param alpha the opacity, from 0 to 1
     * @throws IllegalArgumentException if {@code x} or {@code y} is not finite or {@code alpha} is outside 0 to 1
     */
    @Contract(mutates = "param1")
    public static void drawSwitch(ImDrawList drawList, int id, boolean on, float x, float y, float alpha) {
        Objects.requireNonNull(drawList, "drawList");
        Checks.requireFinite(x, "x");
        Checks.requireFinite(y, "y");
        Checks.requireOpacity(alpha);

        TexturedWidgets.drawSwitch(drawList, id, on, x, y, alpha);
    }

    /**
     * Plays the click of a {@linkplain #toggle toggle} being flipped, for a row laid out by the caller with
     * {@link #drawSwitch}: a lever's click, higher when turned on. Silent with a theme that has no click sound.
     *
     * @param on whether the switch was turned on
     */
    public static void playSwitchSound(boolean on) {
        TexturedWidgets.playSwitchSound(on);
    }

    /**
     * Begins a scrolling child region like {@code ImGui.beginChild(id, width, height, false, flags)}, with the
     * scrollbars of the Assembler look: a thin line with a small handle, and mouse wheel scrolling that glides. Without
     * {@code NoScrollWithMouse} in {@code flags}, the wheel is handled here; with it, it is left to the caller. Call
     * {@link #endChild()} afterwards whatever this returns, as with Dear ImGui's own. Windows begun with
     * {@link ImGuiPanel} have these scrollbars already.
     *
     * @param id the ImGui identifier of the child
     * @param width the width, as for {@code ImGui.beginChild}: 0 fills, a negative one leaves that much room
     * @param height the height, likewise
     * @param flags Dear ImGui's window flags
     * @return whether the child is visible, so that its contents are worth submitting
     * @throws IllegalArgumentException if {@code width} or {@code height} is not finite
     */
    public static boolean beginChild(String id, float width, float height, int flags) {
        Objects.requireNonNull(id, "id");
        Checks.requireFinite(width, "Width");
        Checks.requireFinite(height, "Height");
        ImGuiBackend.requireFrame();

        int scrolling = Scrollbars.hide(id, flags);
        boolean visible = ImGui.beginChild(id, width, height, false, scrolling);
        Scrollbars.unhide();

        if (visible) Scrollbars.draw();

        return visible;
    }

    /**
     * Ends a child region begun with {@link #beginChild}.
     */
    public static void endChild() {
        ImGuiBackend.requireFrame();

        ImGui.endChild();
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
    @Contract(mutates = "param3")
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
     * Submits a dropdown menu: a field with an arrow, which opens a list under it when clicked. Its width is that of
     * Dear ImGui's inputs, set with {@code ImGui.setNextItemWidth}. Like {@code ImGui.beginCombo}, submit the entries
     * with {@link #dropdownOption} and call {@link #endDropdown()} only if this returns {@code true}. Long lists
     * scroll with the mouse wheel.
     *
     * @param id the ImGui identifier of the dropdown
     * @param preview what the field shows, such as the chosen value; may be empty
     * @return whether the list is open
     */
    public static boolean beginDropdown(String id, Component preview) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(preview, "preview");

        return TexturedWidgets.beginDropdown(id, preview);
    }

    /**
     * Submits an entry of an open dropdown. Clicking it closes the list.
     *
     * @param label the text of the entry, which also identifies it
     * @return whether it was clicked
     */
    public static boolean dropdownOption(Component label) {
        Objects.requireNonNull(label, "label");

        return TexturedWidgets.dropdownOption(label);
    }

    /**
     * Ends a dropdown for which {@link #beginDropdown} returned {@code true}.
     */
    public static void endDropdown() {
        TexturedWidgets.endDropdown();
    }

    /**
     * Submits a one line text field, 16 GUI units tall, drawn like NPC Assembler's text box (see
     * {@link ImGuiTextBox}): the text in Minecraft's font, a blinking cursor, undo and redo. Its width is that of Dear
     * ImGui's inputs, set with {@code ImGui.setNextItemWidth}.
     *
     * @param id the ImGui identifier of the field
     * @param value the text being edited
     * @return whether the text changed
     */
    @Contract(mutates = "param2")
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
    @Contract(mutates = "param3")
    public static boolean textField(String id, String hint, ImString value) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(hint, "hint");
        Objects.requireNonNull(value, "value");

        return TexturedWidgets.textField(id, hint, value);
    }

    /**
     * Submits a text field of several lines, drawn like {@link #textField(String, ImString)}. Long lines wrap, and it
     * scrolls when the text is taller than it.
     *
     * @param id the ImGui identifier of the field
     * @param value the text being edited
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @return whether the text changed
     * @throws IllegalArgumentException if the width or height is not positive
     */
    @Contract(mutates = "param2")
    public static boolean textArea(String id, ImString value, float width, float height) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(value, "value");

        return TexturedWidgets.textArea(id, value, width, height);
    }

    /**
     * Whether Enter was pressed in the text field submitted last, for a field that confirms with Enter.
     *
     * @return whether it was
     */
    public static boolean textFieldEntered() {
        return TexturedWidgets.textFieldEntered();
    }

    /**
     * Whether the text field or area submitted last has the keyboard.
     *
     * @return whether it has
     */
    public static boolean textFieldFocused() {
        return TexturedWidgets.textFieldFocused();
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
     * Shows a tooltip whose lines are rendered with {@link ImGuiText}, so Minecraft styles, custom fonts,
     * {@link com.macuguita.assembler_core.client.api.KeyIcons} and
     * {@link com.macuguita.assembler_core.api.text.TextEffect}s all work inside it. On a light panel the tooltip stays
     * dark with white text so colored names remain readable.
     *
     * @param lines the lines to show; nothing is shown if empty
     */
    public static void tooltip(Component... lines) {
        Objects.requireNonNull(lines, "lines");

        tooltip(List.of(lines));
    }

    /**
     * Like {@link #tooltip(Component...)}, taking a list of formatted texts.
     *
     * @param lines the lines to show; nothing is shown if empty
     */
    public static void tooltip(List<? extends FormattedText> lines) {
        Objects.requireNonNull(lines, "lines");

        TexturedWidgets.tooltip(lines);
    }

    /**
     * Begins a tooltip styled for the current panel (dark with white text when opened from a light panel), for custom
     * tooltip contents built with {@link ImGuiText}, items or other widgets. Pair with {@link #endTooltip()}.
     */
    public static void beginTooltip() {
        Tooltips.begin();
    }

    /**
     * Ends a tooltip begun with {@link #beginTooltip()}.
     */
    public static void endTooltip() {
        Tooltips.end();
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
    @Contract(mutates = "param1")
    public static void drawShadowed(ImDrawList drawList, ImGuiSprite sprite, float x, float y, float width,
            float height) {
        Objects.requireNonNull(drawList, "drawList");
        Objects.requireNonNull(sprite, "sprite");

        TexturedWidgets.drawShadowed(drawList, sprite, x, y, width, height);
    }
}
