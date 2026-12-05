package com.macuguita.mod_assembler.client.impl.texture;

import imgui.ImDrawList;
import org.jetbrains.annotations.ApiStatus;

/**
 * Adds parts of one sprite to a draw list. Positions and sizes are in sprite pixels, from the top left corner of the
 * area being drawn; sources are in pixels of the sprite's designed size.
 */
@ApiStatus.Internal
record SpriteQuads(ImDrawList drawList, GuiSprites.Sprite sprite, float x, float y, float pixel, int tint) {
    // Past this many rectangles, repeating a tiny pattern costs more than it shows
    private static final int MAX_TILES = 4096;
    // Keeps rounding errors from adding a sliver of a repetition
    private static final float TOLERANCE = 0.001F;

    void quad(float left, float top, float width, float height, float sourceX, float sourceY, float sourceWidth,
            float sourceHeight, float spriteWidth, float spriteHeight) {
        if (!(width > 0.0F && height > 0.0F && sourceWidth > 0.0F && sourceHeight > 0.0F
                && spriteWidth > 0.0F && spriteHeight > 0.0F)) {
            return;
        }

        drawList.addImage(sprite.textureId(), x + left * pixel, y + top * pixel, x + (left + width) * pixel,
                y + (top + height) * pixel, u(sourceX / spriteWidth), v(sourceY / spriteHeight),
                u((sourceX + sourceWidth) / spriteWidth), v((sourceY + sourceHeight) / spriteHeight), tint);
    }

    // Repeats the source over the area, cutting off the last repetition
    void tiled(float left, float top, float width, float height, float sourceX, float sourceY, float tileWidth,
            float tileHeight, float spriteWidth, float spriteHeight) {
        if (!(width > 0.0F && height > 0.0F && tileWidth > 0.0F && tileHeight > 0.0F)) return;

        int across = (int) Math.ceil(width / tileWidth - TOLERANCE);
        int down = (int) Math.ceil(height / tileHeight - TOLERANCE);

        if ((long) across * down > MAX_TILES) {
            quad(left, top, width, height, sourceX, sourceY, tileWidth, tileHeight, spriteWidth, spriteHeight);
            return;
        }

        for (int i = 0; i < across; i++) {
            float shownWidth = Math.min(tileWidth, width - i * tileWidth);

            for (int j = 0; j < down; j++) {
                float shownHeight = Math.min(tileHeight, height - j * tileHeight);
                quad(left + i * tileWidth, top + j * tileHeight, shownWidth, shownHeight, sourceX, sourceY,
                        shownWidth, shownHeight, spriteWidth, spriteHeight);
            }
        }
    }

    private float u(float fraction) {
        return sprite.u0() + (sprite.u1() - sprite.u0()) * fraction;
    }

    private float v(float fraction) {
        return sprite.v0() + (sprite.v1() - sprite.v0()) * fraction;
    }
}
