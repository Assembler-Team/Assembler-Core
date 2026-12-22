package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;

import com.macuguita.assembler_core.client.impl.texture.ImGuiSpriteImpl;
import com.macuguita.imgui.ImDrawList;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * Draws a GUI sprite or sliced texture with Dear ImGui at any size, scaled the way Minecraft scales it: stretched,
 * tiled, or in nine slices that keep the frame of a panel or button undistorted.
 *
 * <p>Sprites are the images under {@code assets/<namespace>/textures/gui/sprites/}; arbitrary textures elsewhere (such
 * as data-pack dialog frames or custom block skins) work through {@link #ofTexture}. How one scales is set by the
 * {@code gui.scaling} section of its {@code .mcmeta} file, in Minecraft's own format, so resource packs can change
 * both the image and its scaling. An optional {@code assembler_core} section in the same {@code .mcmeta} adds features
 * vanilla lacks:
 * <pre>
 * "assembler_core": {
 *     "padding": { "left": 0, "top": 0, "right": 0, "bottom": 4 },
 *     "fixed": { "width": 67, "height": 71 }
 * }
 * </pre>
 * {@code padding} (an integer or per-side object) extends the drawn sprite past the requested area so notches or bumps
 * protrude without shrinking the layout box. {@code fixed} keeps a top-left sub-region (such as a portrait frame inside
 * a dialog box) at its original size when a nine-sliced texture is drawn taller than its source height.
 *
 * <p>Minecraft 1.20.1 has no GUI sprites of its own; the same files of mods and resource packs work there, but
 * vanilla's sprites do not exist, and sprites do not animate. Minecraft 1.21.1 does not know the {@code stretch_inner}
 * option of nine slices, and ignores it.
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
 * Instances are immutable and cheap: every method that changes something returns a copy. For unsliced textures use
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
    @Contract(value = "_ -> new", pure = true)
    static ImGuiSprite of(ResourceLocation sprite) {
        Objects.requireNonNull(sprite, "sprite");

        return ImGuiSpriteImpl.of(sprite);
    }

    /**
     * Refers to any texture file (including its path and {@code .png}), reading {@code gui.scaling} and optional
     * {@code assembler_core} metadata from its {@code .mcmeta} file. Useful for textures outside
     * {@code textures/gui/sprites/}, such as data-pack dialog boxes.
     *
     * @param texture the full texture location, such as {@code yourmod:textures/gui/dialog/box.png}
     * @return the sprite
     */
    @Contract(value = "_ -> new", pure = true)
    static ImGuiSprite ofTexture(ResourceLocation texture) {
        Objects.requireNonNull(texture, "texture");

        return ImGuiSpriteImpl.ofTexture(texture);
    }

    /**
     * Draws pixels from another texture (such as a runtime {@code DynamicTexture} with a selection outline) while
     * keeping this sprite's scaling, borders, padding and fixed sub-region.
     *
     * @param texture the texture to sample from, obtained in the current frame
     * @return a copy sampling from that texture
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiSprite withTexture(ImGuiTexture texture);

    /**
     * Sets how large a sprite pixel is shown.
     *
     * @param size the length of one sprite pixel in ImGui coordinates
     * @return a copy with that pixel size
     * @throws IllegalArgumentException if the size is not positive
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiSprite withPixelSize(float size);

    /**
     * Tints the sprite: its colors are multiplied by the given one. White, which a sprite starts with, leaves them as
     * they are, and black turns the sprite into its silhouette.
     *
     * @param rgb the color as {@code 0xRRGGBB}
     * @return a copy in that tint
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiSprite withColor(int rgb);

    /**
     * Sets the opacity.
     *
     * @param alpha the opacity, from 0 to 1
     * @return a copy with that opacity
     * @throws IllegalArgumentException if the opacity is out of range
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiSprite withAlpha(float alpha);

    /**
     * Changes how a nine slice is drawn smaller than its borders. Minecraft, and a sprite to begin with, limits every
     * border to half of the drawn size, which also shrinks a large border opposite a small one. The copy returned here
     * keeps both borders as long as they fit, and crops them in proportion only when they do not. Sprites that are not
     * nine slices are unaffected.
     *
     * @return a copy that crops its borders like that
     */
    @Contract(value = "-> new", pure = true)
    ImGuiSprite withCroppedBorders();

    /**
     * Leaves rectangles of the screen out of the sprite, so whatever was drawn before it shows through them. They are
     * cut from the sprite's own triangles, not by clipping, and stay where they are however the sprite is placed: a
     * drop shadow drawn at an offset gets the same holes.
     *
     * @param rectangles four numbers for each rectangle: left, top, right and bottom, in screen coordinates. Copied.
     * @return a copy with those rectangles instead of any earlier ones
     * @throws IllegalArgumentException if the length is not a multiple of four or a coordinate is not finite
     */
    @Contract(value = "_ -> new", pure = true)
    ImGuiSprite withCutouts(float... rectangles);

    /**
     * {@return the natural width of the sprite in sprite pixels, from its scaling metadata or image dimensions}
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    int spriteWidth();

    /**
     * {@return the natural height of the sprite in sprite pixels, from its scaling metadata or image dimensions}
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    int spriteHeight();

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
    @Contract(mutates = "param1")
    void draw(ImDrawList drawList, float x, float y, float width, float height);
}
