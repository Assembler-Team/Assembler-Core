package com.macuguita.assembler_core.client.impl;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class Tints {
    private Tints() {}

    public static final int WHITE = 0xFFFFFF;

    // White, which leaves a texture's colors as they are
    public static int opacity(float alpha) {
        return of(WHITE, alpha);
    }

    // Dear ImGui packs colors with red in the lowest byte, the reverse of 0xRRGGBB
    public static int of(int rgb, float alpha) {
        return Math.round(alpha * 255.0F) << 24 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
    }
}
