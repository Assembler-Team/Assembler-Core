package com.macuguita.mod_assembler.client.api.render;

import java.util.Objects;

import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import imgui.ImDrawList;
import imgui.ImGui;
import org.jetbrains.annotations.ApiStatus;

/**
 * A rectangle of a Minecraft texture that Dear ImGui can draw: a whole texture, a part of one, a sprite of an atlas or
 * a rendered item.
 *
 * <p>Instances come from {@link ImGuiTextures}, {@link ImGuiParticles} and {@link ImGuiItems}. Get a new one every
 * frame instead of keeping it: Minecraft recreates textures when resources are reloaded, animated particles change
 * their sprite and rendered items only exist for the frame they were requested in.
 *
 * <p>The methods here cover the common cases. For anything else, pass {@link #textureId()} and the texture coordinates
 * to Dear ImGui yourself. Pixel art is shown without smoothing, and looks best at a whole multiple of its own size.
 */
@ApiStatus.NonExtendable
public interface ImGuiTexture {
    /**
     * {@return the texture identifier to give to Dear ImGui}
     */
    long textureId();

    /**
     * {@return the horizontal texture coordinate of the left edge, from 0 to 1}
     */
    float u0();

    /**
     * {@return the vertical texture coordinate of the top edge, from 0 to 1}
     */
    float v0();

    /**
     * {@return the horizontal texture coordinate of the right edge, from 0 to 1}
     */
    float u1();

    /**
     * {@return the vertical texture coordinate of the bottom edge, from 0 to 1}
     */
    float v1();

    /**
     * Submits an image widget showing this texture.
     *
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    default void image(float width, float height) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        ImGui.image(textureId(), width, height, u0(), v0(), u1(), v1());
    }

    /**
     * Submits a button showing this texture, surrounded by the frame padding of the current style.
     *
     * @param strId the ImGui identifier of the button, as the texture cannot serve as one
     * @param width the width of the image in ImGui coordinates
     * @param height the height of the image in ImGui coordinates
     * @return whether the button was clicked
     * @throws IllegalArgumentException if width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    default boolean button(String strId, float width, float height) {
        Objects.requireNonNull(strId, "strId");
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        return ImGui.imageButton(strId, textureId(), width, height, u0(), v0(), u1(), v1());
    }

    /**
     * Adds this texture to a draw list, without submitting a widget.
     *
     * @param drawList the draw list to add to
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    default void draw(ImDrawList drawList, float x, float y, float width, float height) {
        Objects.requireNonNull(drawList, "drawList");
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        drawList.addImage(textureId(), x, y, x + width, y + height, u0(), v0(), u1(), v1());
    }

    /**
     * Adds this texture to a draw list with its colors multiplied by a tint, for example to fade it.
     *
     * @param drawList the draw list to add to
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @param tint the color in Dear ImGui's packed form, as {@link ImGui#getColorU32(int)} returns it
     * @throws IllegalArgumentException if width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    default void draw(ImDrawList drawList, float x, float y, float width, float height, int tint) {
        Objects.requireNonNull(drawList, "drawList");
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        drawList.addImage(textureId(), x, y, x + width, y + height, u0(), v0(), u1(), v1(), tint);
    }
}
