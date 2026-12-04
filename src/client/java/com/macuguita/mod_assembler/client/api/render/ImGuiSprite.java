package com.macuguita.mod_assembler.client.api.render;

import java.util.Objects;

import com.macuguita.mod_assembler.client.impl.texture.ImGuiSpriteImpl;
import imgui.ImDrawList;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * Draws one of Minecraft's GUI sprites with Dear ImGui at any size, scaled the way Minecraft scales it: stretched,
 * tiled, or in nine slices that keep the frame of a panel or button undistorted.
 *
 * <p>Sprites are the images under {@code assets/<namespace>/textures/gui/sprites/}. How one scales is set by the
 * {@code gui.scaling} section of its {@code .mcmeta} file, in Minecraft's own format, so resource packs can change
 * both the image and its scaling. Minecraft 1.20.1 has no GUI sprites of its own; the same files of mods and resource
 * packs work there, but vanilla's sprites do not exist, and sprites do not animate. Minecraft 1.21.1 does not know the
 * {@code stretch_inner} option of nine slices, and ignores it.
 *
 * <p>Usage:
 * <pre>
 * 1. add textures/gui/sprites/panel.png to your assets, with a panel.png.mcmeta describing its slices
 * 2. every frame, inside an ImGui frame: ImGuiSprite.of(yourmod:panel).draw(drawList, x, y, width, height)
 *        or .image(width, height) as a widget
 * </pre>
 *
 * <p>A drop shadow is the sprite drawn first, offset, in a translucent color:
 * {@code sprite.withColor(0x000000).withAlpha(0.4F)}.
 *
 * <p>Sprite pixels are shown at the size of Minecraft's GUI units, unless {@linkplain #withPixelSize set otherwise}.
 * Instances are immutable and cheap: every method that changes something returns a copy. For other textures use
 * {@link ImGuiTextures}. Drawing must happen on the render thread.
 */
@ApiStatus.NonExtendable
public interface ImGuiSprite {
    /**
     * Refers to a GUI sprite, untinted, opaque and with sprite pixels as large as GUI units. A sprite that does not
     * exist shows as Minecraft's missing texture.
     *
     * @param sprite the identifier of the sprite, as given to Minecraft's own sprite drawing, such as
     *        {@code minecraft:widget/button}
     * @return the sprite
     */
    static ImGuiSprite of(ResourceLocation sprite) {
        Objects.requireNonNull(sprite, "sprite");

        return ImGuiSpriteImpl.of(sprite);
    }

    /**
     * Sets how large a sprite pixel is shown.
     *
     * @param size the length of one sprite pixel in ImGui coordinates
     * @return a copy with that pixel size
     * @throws IllegalArgumentException if the size is not positive
     */
    ImGuiSprite withPixelSize(float size);

    /**
     * Tints the sprite: its colors are multiplied by the given one. White, which a sprite starts with, leaves them as
     * they are, and black turns the sprite into its silhouette.
     *
     * @param rgb the color as {@code 0xRRGGBB}
     * @return a copy in that tint
     */
    ImGuiSprite withColor(int rgb);

    /**
     * Sets the opacity.
     *
     * @param alpha the opacity, from 0 to 1
     * @return a copy with that opacity
     * @throws IllegalArgumentException if the opacity is out of range
     */
    ImGuiSprite withAlpha(float alpha);

    /**
     * Submits a widget showing the sprite at a size.
     *
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if the width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void image(float width, float height);

    /**
     * Adds the sprite at a size to a draw list, without submitting a widget.
     *
     * @param drawList the draw list to add to
     * @param x the left edge in screen coordinates
     * @param y the top edge in screen coordinates
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @throws IllegalArgumentException if the width or height is not positive
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void draw(ImDrawList drawList, float x, float y, float width, float height);
}
