package com.macuguita.assembler_core.client.impl.texture;

import com.macuguita.imgui.ImDrawList;
import org.jetbrains.annotations.ApiStatus;

/**
 * Adds parts of one sprite to a draw list. Positions and sizes are in sprite pixels, from the top left corner of the
 * area being drawn; sources are in pixels of the sprite's designed size.
 */
@ApiStatus.Internal
record SpriteQuads(ImDrawList drawList, GuiSprites.Sprite sprite, float x, float y, float pixel, int tint,
        float[] cutouts) {
    // Past this many rectangles, repeating a tiny pattern costs more than it shows. Enough for tiles of 8
    // screen pixels over a 4K screen.
    private static final int MAX_TILES = 1 << 18;
    // Keeps rounding errors from adding a sliver of a repetition
    private static final float TOLERANCE = 0.001F;

    void quad(float left, float top, float width, float height, float sourceX, float sourceY, float sourceWidth,
            float sourceHeight, float spriteWidth, float spriteHeight) {
        if (!(width > 0.0F && height > 0.0F && sourceWidth > 0.0F && sourceHeight > 0.0F
                && spriteWidth > 0.0F && spriteHeight > 0.0F)) {
            return;
        }

        cut(0, x + left * pixel, y + top * pixel, x + (left + width) * pixel, y + (top + height) * pixel,
                u(sourceX / spriteWidth), v(sourceY / spriteHeight), u((sourceX + sourceWidth) / spriteWidth),
                v((sourceY + sourceHeight) / spriteHeight));
    }

    // Adds a quad in screen coordinates without the cutouts from the given index on, splitting it around the first
    // one it overlaps
    private void cut(int from, float minX, float minY, float maxX, float maxY, float u0, float v0, float u1,
            float v1) {
        if (!(maxX > minX && maxY > minY)) return;

        for (int i = from; i < cutouts.length; i += 4) {
            float cutLeft = cutouts[i];
            float cutTop = cutouts[i + 1];
            float cutRight = cutouts[i + 2];
            float cutBottom = cutouts[i + 3];

            if (cutLeft >= cutRight || cutTop >= cutBottom
                    || cutLeft >= maxX || cutRight <= minX || cutTop >= maxY || cutBottom <= minY) {
                continue;
            }

            float perX = (u1 - u0) / (maxX - minX);
            float perY = (v1 - v0) / (maxY - minY);
            float top = Math.max(minY, cutTop);
            float bottom = Math.min(maxY, cutBottom);
            float left = Math.min(maxX, cutLeft);
            float right = Math.max(minX, cutRight);
            float vTop = v0 + (top - minY) * perY;
            float vBottom = v0 + (bottom - minY) * perY;
            cut(i + 4, minX, minY, maxX, top, u0, v0, u1, vTop);
            cut(i + 4, minX, bottom, maxX, maxY, u0, vBottom, u1, v1);
            cut(i + 4, minX, top, left, bottom, u0, vTop, u0 + (left - minX) * perX, vBottom);
            cut(i + 4, right, top, maxX, bottom, u0 + (right - minX) * perX, vTop, u1, vBottom);
            return;
        }

        drawList.addImage(sprite.textureId(), minX, minY, maxX, maxY, u0, v0, u1, v1, tint);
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
