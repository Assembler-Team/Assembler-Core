package com.macuguita.assembler_core.client.impl.render;

import java.util.Optional;

import org.jetbrains.annotations.ApiStatus;

/**
 * Hands out areas of a square texture, packed into rows from the top left.
 */
@ApiStatus.Internal
public final class ShelfPacker {
    private int nextX;
    private int nextY;
    private int rowHeight;

    // In pixels from the top left corner of the texture
    public record Position(int x, int y) {}

    public Optional<Position> add(int width, int height, int size) {
        if (width <= 0 || height <= 0 || size <= 0) return Optional.empty();

        boolean newRow = nextX + width > size;
        int x = newRow ? 0 : nextX;
        int y = newRow ? nextY + rowHeight : nextY;

        if (width > size || y + height > size) return Optional.empty();

        rowHeight = newRow ? height : Math.max(rowHeight, height);
        nextX = x + width;
        nextY = y;

        return Optional.of(new Position(x, y));
    }

    int usedHeight() {
        return nextY + rowHeight;
    }

    public void reset() {
        nextX = 0;
        nextY = 0;
        rowHeight = 0;
    }
}
