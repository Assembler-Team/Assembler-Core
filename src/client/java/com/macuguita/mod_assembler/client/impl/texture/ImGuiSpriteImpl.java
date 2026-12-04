package com.macuguita.mod_assembler.client.impl.texture;

import java.util.Objects;

import com.macuguita.mod_assembler.client.api.render.ImGuiSprite;
import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.GuiScales;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import com.macuguita.mod_assembler.client.impl.Tints;
import imgui.ImDrawList;
import imgui.ImGui;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
//? if >=1.21 {
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
//?} else {
/*import com.macuguita.mod_assembler.client.impl.backport.GuiSpriteScaling;
*///?}

@ApiStatus.Internal
public record ImGuiSpriteImpl(ResourceLocation sprite, @Nullable Float pixelSize, int color, float alpha)
        implements ImGuiSprite {
    public static ImGuiSprite of(ResourceLocation sprite) {
        return new ImGuiSpriteImpl(sprite, null, Tints.WHITE, 1.0F);
    }

    @Override
    public ImGuiSprite withPixelSize(float size) {
        Checks.requirePositive(size, "Pixel size");

        return new ImGuiSpriteImpl(sprite, size, color, alpha);
    }

    @Override
    public ImGuiSprite withColor(int rgb) {
        return new ImGuiSpriteImpl(sprite, pixelSize, rgb & Tints.WHITE, alpha);
    }

    @Override
    public ImGuiSprite withAlpha(float alpha) {
        Checks.requireOpacity(alpha);

        return new ImGuiSpriteImpl(sprite, pixelSize, color, alpha);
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
        SpriteQuads quads = new SpriteQuads(drawList, GuiSprites.get(sprite), x, y, pixel, Tints.of(color, alpha));
        GuiSpriteScaling scaling = quads.sprite().scaling();

        // The size in sprite pixels, the unit Minecraft's scaling rules are written in
        float columns = width / pixel;
        float rows = height / pixel;

        if (scaling instanceof GuiSpriteScaling.Tile tile) {
            quads.tiled(0.0F, 0.0F, columns, rows, 0.0F, 0.0F, tile.width(), tile.height(), tile.width(),
                    tile.height());
        } else if (scaling instanceof GuiSpriteScaling.NineSlice nineSlice) {
            nineSlices(quads, nineSlice, columns, rows);
        } else {
            quads.quad(0.0F, 0.0F, columns, rows, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    // The rules of Minecraft's own drawing of nine slices
    private static void nineSlices(SpriteQuads quads, GuiSpriteScaling.NineSlice nineSlice, float width,
            float height) {
        int spriteWidth = nineSlice.width();
        int spriteHeight = nineSlice.height();
        float left = Math.min(nineSlice.border().left(), width / 2.0F);
        float right = Math.min(nineSlice.border().right(), width / 2.0F);
        float top = Math.min(nineSlice.border().top(), height / 2.0F);
        float bottom = Math.min(nineSlice.border().bottom(), height / 2.0F);
        float innerWidth = width - left - right;
        float innerHeight = height - top - bottom;
        float sourceWidth = spriteWidth - left - right;
        float sourceHeight = spriteHeight - top - bottom;
        float farX = width - right;
        float farY = height - bottom;
        float sourceFarX = spriteWidth - right;
        float sourceFarY = spriteHeight - bottom;

        // Corners
        quads.quad(0.0F, 0.0F, left, top, 0.0F, 0.0F, left, top, spriteWidth, spriteHeight);
        quads.quad(farX, 0.0F, right, top, sourceFarX, 0.0F, right, top, spriteWidth, spriteHeight);
        quads.quad(0.0F, farY, left, bottom, 0.0F, sourceFarY, left, bottom, spriteWidth, spriteHeight);
        quads.quad(farX, farY, right, bottom, sourceFarX, sourceFarY, right, bottom, spriteWidth, spriteHeight);

        // Edges and middle, which either stretch or repeat
        if (stretchesInner(nineSlice)) {
            quads.quad(left, 0.0F, innerWidth, top, left, 0.0F, sourceWidth, top, spriteWidth, spriteHeight);
            quads.quad(left, farY, innerWidth, bottom, left, sourceFarY, sourceWidth, bottom, spriteWidth,
                    spriteHeight);
            quads.quad(0.0F, top, left, innerHeight, 0.0F, top, left, sourceHeight, spriteWidth, spriteHeight);
            quads.quad(farX, top, right, innerHeight, sourceFarX, top, right, sourceHeight, spriteWidth, spriteHeight);
            quads.quad(left, top, innerWidth, innerHeight, left, top, sourceWidth, sourceHeight, spriteWidth,
                    spriteHeight);
        } else {
            quads.tiled(left, 0.0F, innerWidth, top, left, 0.0F, sourceWidth, top, spriteWidth, spriteHeight);
            quads.tiled(left, farY, innerWidth, bottom, left, sourceFarY, sourceWidth, bottom, spriteWidth,
                    spriteHeight);
            quads.tiled(0.0F, top, left, innerHeight, 0.0F, top, left, sourceHeight, spriteWidth, spriteHeight);
            quads.tiled(farX, top, right, innerHeight, sourceFarX, top, right, sourceHeight, spriteWidth, spriteHeight);
            quads.tiled(left, top, innerWidth, innerHeight, left, top, sourceWidth, sourceHeight, spriteWidth,
                    spriteHeight);
        }
    }

    private static boolean stretchesInner(GuiSpriteScaling.NineSlice nineSlice) {
        //? if >=1.21 && <26.1 {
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
