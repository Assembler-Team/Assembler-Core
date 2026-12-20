package com.macuguita.assembler_core.client.api.widget;

import java.util.Objects;

import com.macuguita.assembler_core.client.impl.widget.ImGuiButtonImpl;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * A textured button of the Assembler look with a label in Minecraft's own font.
 *
 * <p>Usage:
 * <pre>
 * every frame, inside an ImGui window:
 *     if ImGuiButton.of(Component.literal("Delete")).withStyle(DANGER).submit():
 *         delete()
 * </pre>
 *
 * <p>A button is as wide as its label needs and 20 GUI units tall, unless sized otherwise. A label wider than the
 * button scrolls. Between {@code ImGui.beginDisabled()} and {@code ImGui.endDisabled()} it is drawn disabled and
 * cannot be clicked. Buttons are told apart by their label, so two with the same one in a window need
 * {@link #withId} or {@code ImGui.pushID}. Instances are immutable and cheap: every method that changes something
 * returns a copy.
 */
@ApiStatus.NonExtendable
public interface ImGuiButton {
    /**
     * Describes an ordinary button, in the style {@link ImGuiButtonStyle#NORMAL}.
     *
     * @param label the text on it
     * @return the button
     */
    @Contract(value = "_ -> new", pure = true)
    static ImGuiButton of(Component label) {
        Objects.requireNonNull(label, "label");

        return ImGuiButtonImpl.of(label);
    }

    /**
     * Sets what the button is for, which decides how it looks.
     *
     * @param style the style
     * @return a copy in that style
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiButton withStyle(ImGuiButtonStyle style);

    /**
     * Uses other GUI sprites, scaled as their {@code .mcmeta} files say.
     *
     * @param normal the sprite of an idle button
     * @param highlighted the sprite of a button under the mouse
     * @param disabled the sprite of a disabled button
     * @return a copy with those sprites
     */
    @Contract(value = "_, _, _ -> new", pure = true)
    ImGuiButton withSprites(ResourceLocation normal, ResourceLocation highlighted, ResourceLocation disabled);

    /**
     * Adds a 16 by 16 GUI unit icon at the left.
     *
     * @param icon the GUI sprite of the icon
     * @return a copy with the icon
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiButton withIcon(ResourceLocation icon);

    /**
     * Sets the size.
     *
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @return a copy of that size
     * @throws IllegalArgumentException if the width or height is not positive
     */
    @Contract(value = "_, _ -> new", pure = true)
    ImGuiButton withSize(float width, float height);

    /**
     * Makes the button as wide as the space left in the window.
     *
     * @return a copy that fills the width
     */
    @Contract(value = "-> new", pure = true)
    ImGuiButton filled();

    /**
     * Tells the button apart from others by something else than its label.
     *
     * @param id the ImGui identifier, unique among the widgets around it
     * @return a copy with that identifier
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiButton withId(String id);

    /**
     * Submits the button.
     *
     * @return whether it was clicked
     * @throws IllegalStateException if called outside an ImGui frame
     */
    boolean submit();
}
