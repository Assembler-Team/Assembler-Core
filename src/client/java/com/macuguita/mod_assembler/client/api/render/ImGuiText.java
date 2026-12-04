package com.macuguita.mod_assembler.client.api.render;

import java.util.Objects;

import com.macuguita.mod_assembler.client.api.ImGuiHudEvents;
import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.impl.text.ImGuiTextImpl;
import imgui.ImDrawList;
import net.minecraft.network.chat.FormattedText;
import org.jetbrains.annotations.ApiStatus;

/**
 * Text drawn by Minecraft itself, shown with Dear ImGui. Everything the game can do with text works: resource pack
 * fonts, including bitmap and TrueType ones, the fonts and styles of components, glyphs used as icons and obfuscated
 * text. It is sized like text in Minecraft's own GUI.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}, every frame:
 * <pre>
 * 1. ImGuiText text = ImGuiText.of(component), then adjust it with the with... methods
 * 2. measure it if needed: text.width(), text.height()
 * 3. show it: text.submit() as a widget, or text.draw(drawList, x, y)
 * </pre>
 *
 * <p>Rendered lines are kept between frames, so unchanging text costs little. Text that changes by itself, as with a
 * resource pack's animated text shader, has to ask to be {@linkplain #redrawnEveryFrame redrawn every frame};
 * obfuscated text is recognized without that.
 *
 * <p>Instances are immutable and cheap: every {@code with} method returns a changed copy. For text that should look
 * like the rest of an ImGui interface instead, use {@link ImGuiComponents}.
 *
 * <p>Measuring and showing must happen on the render thread, inside an ImGui frame.
 */
@ApiStatus.NonExtendable
public interface ImGuiText {
    /**
     * Creates white text without a shadow, wrapped only at its line breaks.
     *
     * @param text the text, such as a {@link net.minecraft.network.chat.Component}
     * @return the text
     */
    static ImGuiText of(FormattedText text) {
        Objects.requireNonNull(text, "text");

        return ImGuiTextImpl.of(text);
    }

    /**
     * {@return a copy with the drop shadow of Minecraft's text}
     */
    ImGuiText withShadow();

    /**
     * Sets the color of the parts of the text that have none of their own.
     *
     * @param rgb the color as {@code 0xRRGGBB}
     * @return a copy in that color
     */
    ImGuiText withColor(int rgb);

    /**
     * Sets the opacity of the whole text.
     *
     * @param alpha the opacity, from 0 to 1
     * @return a copy with that opacity
     * @throws IllegalArgumentException if the opacity is out of range
     */
    ImGuiText withAlpha(float alpha);

    /**
     * Sets the size relative to the text of Minecraft's GUI. Whole numbers keep pixel fonts even.
     *
     * @param scale the factor, 1 being the size of Minecraft's GUI text
     * @return a copy at that size
     * @throws IllegalArgumentException if the factor is not positive
     */
    ImGuiText withScale(float scale);

    /**
     * Breaks lines the way Minecraft does, so none is wider than the given width.
     *
     * @param width the width in ImGui coordinates
     * @return a wrapped copy
     * @throws IllegalArgumentException if the width is not positive
     */
    ImGuiText wrapped(float width);

    /**
     * {@return a copy with each line centered within the widest one}
     */
    ImGuiText centered();

    /**
     * Sets the distance from one line to the next.
     *
     * @param guiUnits the distance in Minecraft GUI units before scaling; Minecraft's own is 9
     * @return a copy with that line height
     * @throws IllegalArgumentException if the distance is not positive
     */
    ImGuiText withLineHeight(float guiUnits);

    /**
     * Renders the text anew in every frame instead of keeping it. Needed when what it looks like changes over time or
     * with its position, in ways its content does not show: a resource pack replacing Minecraft's text shaders can do
     * that.
     *
     * @return a copy that is always redrawn
     */
    ImGuiText redrawnEveryFrame();

    /**
     * {@return the number of lines after wrapping}
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    int lineCount();

    /**
     * {@return the width of the widest line in ImGui coordinates}
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    float width();

    /**
     * {@return the height of all lines in ImGui coordinates}
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    float height();

    /**
     * Submits a widget showing the text.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void submit();

    /**
     * Adds the text to a draw list, without submitting a widget.
     *
     * @param drawList the draw list to add to
     * @param x the left edge in screen coordinates
     * @param y the top edge of the first line in screen coordinates
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void draw(ImDrawList drawList, float x, float y);
}
