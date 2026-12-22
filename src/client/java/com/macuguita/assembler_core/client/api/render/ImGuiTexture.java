package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;

import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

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
    @Contract(pure = true)
    long textureId();

    /**
     * {@return the horizontal texture coordinate of the left edge, from 0 to 1}
     */
    @Contract(pure = true)
    float u0();

    /**
     * {@return the vertical texture coordinate of the top edge, from 0 to 1}
     */
    @Contract(pure = true)
    float v0();

    /**
     * {@return the horizontal texture coordinate of the right edge, from 0 to 1}
     */
    @Contract(pure = true)
    float u1();

    /**
     * {@return the vertical texture coordinate of the bottom edge, from 0 to 1}
     */
    @Contract(pure = true)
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
    @Contract(mutates = "param1")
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
    @Contract(mutates = "param1")
    default void draw(ImDrawList drawList, float x, float y, float width, float height, int tint) {
        Objects.requireNonNull(drawList, "drawList");
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        ImGuiBackend.requireFrame();

        drawList.addImage(textureId(), x, y, x + width, y + height, u0(), v0(), u1(), v1(), tint);
    }

    /**
     * Adds this texture to a draw list, rotated around a pivot point.
     *
     * @param drawList     the draw list to add to
     * @param x            the unrotated left edge in screen coordinates
     * @param y            the unrotated top edge in screen coordinates
     * @param width        the width in ImGui coordinates
     * @param height       the height in ImGui coordinates
     * @param pivotX       horizontal pivot as a fraction of {@code width} (0 is left, 0.5 is center, 1 is right)
     * @param pivotY       vertical pivot as a fraction of {@code height} (0 is top, 0.5 is center, 1 is bottom)
     * @param angleRadians clockwise rotation angle in radians
     * @throws IllegalArgumentException if width or height is not positive, or a coordinate, pivot or angle is not
     *                                  finite
     * @throws IllegalStateException    if called outside an ImGui frame
     */
    @Contract(mutates = "param1")
    default void drawRotated(ImDrawList drawList, float x, float y, float width, float height, float pivotX,
            float pivotY, float angleRadians) {
        drawRotated(drawList, x, y, width, height, pivotX, pivotY, angleRadians, 0xFFFFFFFF);
    }

    /**
     * Adds this texture to a draw list, rotated around a pivot point and multiplied by a tint.
     *
     * @param drawList     the draw list to add to
     * @param x            the unrotated left edge in screen coordinates
     * @param y            the unrotated top edge in screen coordinates
     * @param width        the width in ImGui coordinates
     * @param height       the height in ImGui coordinates
     * @param pivotX       horizontal pivot as a fraction of {@code width} (0 is left, 0.5 is center, 1 is right)
     * @param pivotY       vertical pivot as a fraction of {@code height} (0 is top, 0.5 is center, 1 is bottom)
     * @param angleRadians clockwise rotation angle in radians
     * @param tint         the color in Dear ImGui's packed form, as {@link ImGui#getColorU32(int)} returns it
     * @throws IllegalArgumentException if width or height is not positive, or a coordinate, pivot or angle is not
     *                                  finite
     * @throws IllegalStateException    if called outside an ImGui frame
     */
    @Contract(mutates = "param1")
    default void drawRotated(ImDrawList drawList, float x, float y, float width, float height, float pivotX,
            float pivotY, float angleRadians, int tint) {
        Objects.requireNonNull(drawList, "drawList");
        Checks.requireFinite(x, "X");
        Checks.requireFinite(y, "Y");
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        Checks.requireFinite(pivotX, "Pivot X");
        Checks.requireFinite(pivotY, "Pivot Y");
        Checks.requireFinite(angleRadians, "Angle");
        ImGuiBackend.requireFrame();

        float px = x + width * pivotX;
        float py = y + height * pivotY;
        float left = -width * pivotX;
        float right = width + left;
        float top = -height * pivotY;
        float bottom = height + top;
        float cos = (float) Math.cos(angleRadians);
        float sin = (float) Math.sin(angleRadians);

        float x1 = px + left * cos - top * sin;
        float y1 = py + left * sin + top * cos;
        float x2 = px + right * cos - top * sin;
        float y2 = py + right * sin + top * cos;
        float x3 = px + right * cos - bottom * sin;
        float y3 = py + right * sin + bottom * cos;
        float x4 = px + left * cos - bottom * sin;
        float y4 = py + left * sin + bottom * cos;

        drawList.addImageQuad(textureId(), x1, y1, x2, y2, x3, y3, x4, y4,
                u0(), v0(), u1(), v0(), u1(), v1(), u0(), v1(), tint);
    }
}
