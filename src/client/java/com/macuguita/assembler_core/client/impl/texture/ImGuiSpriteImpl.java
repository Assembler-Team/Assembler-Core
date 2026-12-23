package com.macuguita.assembler_core.client.impl.texture;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

@ApiStatus.Internal
public record ImGuiSpriteImpl(ResourceLocation location, Source source, @Nullable ImGuiTexture textureOverride,
        @Nullable Float pixelSize, int color, float alpha, BorderFit borderFit, float[] cutouts) implements ImGuiSprite {
    public enum Source {
        GUI_SPRITE,
        TEXTURE
    }

    // What happens to the borders of a nine slice drawn smaller than them
    public enum BorderFit {
        HALVE,
        CROP
    }

    private static final float[] NO_CUTOUTS = {};

    public static ImGuiSprite of(ResourceLocation sprite) {
        return new ImGuiSpriteImpl(sprite, Source.GUI_SPRITE, null, null, Tints.WHITE, 1.0F,
                BorderFit.HALVE, NO_CUTOUTS);
    }

    public static ImGuiSprite ofTexture(ResourceLocation texture) {
        return new ImGuiSpriteImpl(texture, Source.TEXTURE, null, null, Tints.WHITE, 1.0F,
                BorderFit.HALVE, NO_CUTOUTS);
    }

    @Override
    public ImGuiSprite withTexture(ImGuiTexture texture) {
        Objects.requireNonNull(texture, "texture");

        return new ImGuiSpriteImpl(location, source, texture, pixelSize, color, alpha, borderFit, cutouts);
    }

    @Override
    public ImGuiSprite withPixelSize(float size) {
        Checks.requirePositive(size, "Pixel size");

        return new ImGuiSpriteImpl(location, source, textureOverride, size, color, alpha, borderFit, cutouts);
    }

    @Override
    public ImGuiSprite withColor(int rgb) {
        return new ImGuiSpriteImpl(location, source, textureOverride, pixelSize, rgb & Tints.WHITE, alpha, borderFit,
                cutouts);
    }

    @Override
    public ImGuiSprite withAlpha(float alpha) {
        Checks.requireOpacity(alpha);

        return new ImGuiSpriteImpl(location, source, textureOverride, pixelSize, color, alpha, borderFit, cutouts);
    }

    @Override
    public ImGuiSprite withCroppedBorders() {
        return new ImGuiSpriteImpl(location, source, textureOverride, pixelSize, color, alpha, BorderFit.CROP, cutouts);
    }

    @Override
    public ImGuiSprite withCutouts(float... rectangles) {
        Objects.requireNonNull(rectangles, "rectangles");

        if (rectangles.length % 4 != 0) {
            throw new IllegalArgumentException("Cutouts take four numbers each, but got " + rectangles.length);
        }

        for (float coordinate : rectangles) {
            Checks.requireFinite(coordinate, "Cutout coordinate");
        }

        float[] copy = rectangles.length == 0 ? NO_CUTOUTS : rectangles.clone();

        return new ImGuiSpriteImpl(location, source, textureOverride, pixelSize, color, alpha, borderFit, copy);
    }

    @Override
    public int spriteWidth() {
        ImGuiBackend.requireFrame();

        return resolve().width();
    }

    @Override
    public int spriteHeight() {
        ImGuiBackend.requireFrame();

        return resolve().height();
    }

    @Override
    public void image(float width, float height) {
        requireArea(width, height);
        ImGuiBackend.requireFrame();

        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy(width, height);

        if (ImGui.isItemVisible()) draw(ImGui.getWindowDrawList(), x, y, width, height);
    }

    @Override
    public void draw(ImDrawList drawList, float x, float y, float width, float height) {
        Objects.requireNonNull(drawList, "drawList");
        requireArea(width, height);
        ImGuiBackend.requireFrame();

        if (alpha <= 0.0F) return;

        float pixel = pixelSize != null ? pixelSize : GuiScales.guiPixel();
        GuiSprites.Sprite resolved = resolve();
        SpriteMetadata.Padding padding = resolved.extras().padding();
        // Starting on a whole screen pixel, like text: scrolled by part of a pixel, a sprite would otherwise move
        // against the text on it, and its edges would change thickness from one frame to the next
        float framebufferScale = GuiScales.framebufferScale();
        float drawX = Math.round((x - padding.left() * pixel) * framebufferScale) / framebufferScale;
        float drawY = Math.round((y - padding.top() * pixel) * framebufferScale) / framebufferScale;
        // The size in sprite pixels, the unit Minecraft's scaling rules are written in
        float columns = width / pixel + padding.left() + padding.right();
        float rows = height / pixel + padding.top() + padding.bottom();

        if (!(columns > 0.0F && rows > 0.0F)) return;

        SpriteQuads quads = new SpriteQuads(drawList, resolved, drawX, drawY, pixel, Tints.of(color, alpha),
                cutouts);
        GuiSpriteScaling scaling = resolved.scaling();

        if (scaling instanceof GuiSpriteScaling.Tile tile) {
            quads.tiled(0.0F, 0.0F, columns, rows, 0.0F, 0.0F, tile.width(), tile.height(), tile.width(),
                    tile.height());
        } else if (scaling instanceof GuiSpriteScaling.NineSlice nineSlice) {
            nineSlices(quads, nineSlice, resolved.extras().fixed(), borderFit, columns, rows);
        } else {
            quads.quad(0.0F, 0.0F, columns, rows, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private GuiSprites.Sprite resolve() {
        GuiSprites.Sprite base = source == Source.GUI_SPRITE
                ? GuiSprites.get(location)
                : GuiSprites.getTexture(location);

        if (textureOverride == null) return base;

        return new GuiSprites.Sprite(textureOverride.textureId(), textureOverride.u0(), textureOverride.v0(),
                textureOverride.u1(), textureOverride.v1(), base.scaling(), base.extras(), base.width(), base.height());
    }

    // The rules of Minecraft's own drawing of nine slices, extended with an optional fixed top-left sub-region
    private static void nineSlices(SpriteQuads quads, GuiSpriteScaling.NineSlice nineSlice,
            SpriteMetadata.Fixed fixed, BorderFit borderFit, float width, float height) {
        int spriteWidth = nineSlice.width();
        int spriteHeight = nineSlice.height();
        int borderLeft = nineSlice.border().left();
        int borderRight = nineSlice.border().right();
        int borderTop = nineSlice.border().top();
        int borderBottom = nineSlice.border().bottom();
        float left = nearBorder(borderLeft, borderRight, width, borderFit);
        float right = nearBorder(borderRight, borderLeft, width, borderFit);
        float top = nearBorder(borderTop, borderBottom, height, borderFit);
        float bottom = nearBorder(borderBottom, borderTop, height, borderFit);
        float innerWidth = width - left - right;
        float innerHeight = height - top - bottom;
        float sourceWidth = spriteWidth - left - right;
        float sourceHeight = spriteHeight - top - bottom;
        float farX = width - right;
        float farY = height - bottom;
        float sourceFarX = spriteWidth - right;
        float sourceFarY = spriteHeight - bottom;
        boolean stretch = stretchesInner(nineSlice);

        // A fixed top-left region (such as a portrait frame) keeps its size when drawn taller than the texture:
        // those columns repeat the plain rows below it instead of stretching the frame
        float fixedWidth = 0.0F;

        if (fixed.width() > 0 && fixed.height() > 0 && fixed.width() <= borderLeft && left == borderLeft
                && top == borderTop && height > spriteHeight) {
            float fixedTop = fixed.height();
            float fixedBottom = Math.min(borderBottom, spriteHeight - fixedTop - 1.0F);

            if (fixedBottom >= 0.0F) {
                fixedWidth = fixed.width();
                float fillSourceHeight = spriteHeight - fixedTop - fixedBottom;
                float fillDestHeight = height - fixedTop - fixedBottom;
                quads.quad(0.0F, 0.0F, fixedWidth, fixedTop, 0.0F, 0.0F, fixedWidth, fixedTop, spriteWidth,
                        spriteHeight);

                if (stretch) {
                    quads.quad(0.0F, fixedTop, fixedWidth, fillDestHeight, 0.0F, fixedTop, fixedWidth,
                            fillSourceHeight, spriteWidth, spriteHeight);
                } else {
                    quads.tiled(0.0F, fixedTop, fixedWidth, fillDestHeight, 0.0F, fixedTop, fixedWidth,
                            fillSourceHeight, spriteWidth, spriteHeight);
                }

                quads.quad(0.0F, height - fixedBottom, fixedWidth, fixedBottom, 0.0F, spriteHeight - fixedBottom,
                        fixedWidth, fixedBottom, spriteWidth, spriteHeight);
            }
        }

        // Corners (left corners skip any fixed columns already drawn)
        quads.quad(fixedWidth, 0.0F, left - fixedWidth, top, fixedWidth, 0.0F, left - fixedWidth, top, spriteWidth,
                spriteHeight);
        quads.quad(farX, 0.0F, right, top, sourceFarX, 0.0F, right, top, spriteWidth, spriteHeight);
        quads.quad(fixedWidth, farY, left - fixedWidth, bottom, fixedWidth, sourceFarY, left - fixedWidth, bottom,
                spriteWidth, spriteHeight);
        quads.quad(farX, farY, right, bottom, sourceFarX, sourceFarY, right, bottom, spriteWidth, spriteHeight);

        // Edges and middle, which either stretch or repeat
        if (stretch) {
            quads.quad(left, 0.0F, innerWidth, top, left, 0.0F, sourceWidth, top, spriteWidth, spriteHeight);
            quads.quad(left, farY, innerWidth, bottom, left, sourceFarY, sourceWidth, bottom, spriteWidth,
                    spriteHeight);
            quads.quad(fixedWidth, top, left - fixedWidth, innerHeight, fixedWidth, top, left - fixedWidth,
                    sourceHeight, spriteWidth, spriteHeight);
            quads.quad(farX, top, right, innerHeight, sourceFarX, top, right, sourceHeight, spriteWidth, spriteHeight);
            quads.quad(left, top, innerWidth, innerHeight, left, top, sourceWidth, sourceHeight, spriteWidth,
                    spriteHeight);
        } else {
            quads.tiled(left, 0.0F, innerWidth, top, left, 0.0F, sourceWidth, top, spriteWidth, spriteHeight);
            quads.tiled(left, farY, innerWidth, bottom, left, sourceFarY, sourceWidth, bottom, spriteWidth,
                    spriteHeight);
            quads.tiled(fixedWidth, top, left - fixedWidth, innerHeight, fixedWidth, top, left - fixedWidth,
                    sourceHeight, spriteWidth, spriteHeight);
            quads.tiled(farX, top, right, innerHeight, sourceFarX, top, right, sourceHeight, spriteWidth, spriteHeight);
            quads.tiled(left, top, innerWidth, innerHeight, left, top, sourceWidth, sourceHeight, spriteWidth,
                    spriteHeight);
        }
    }

    // How much of a border is drawn when the whole sprite is length long, with the other border opposite to it
    private static float nearBorder(int border, int opposite, float length, BorderFit borderFit) {
        if (borderFit == BorderFit.HALVE) return Math.min(border, length / 2.0F);

        return border + opposite <= length ? border : length * border / (border + opposite);
    }

    private static boolean stretchesInner(GuiSpriteScaling.NineSlice nineSlice) {
        //? if >=1.20.2 <1.21.2 {
        return false;
        //?} else {
        /*return nineSlice.stretchInner();
        *///?}
    }

    private static void requireArea(float width, float height) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
    }
}
