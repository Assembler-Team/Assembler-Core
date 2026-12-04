package com.macuguita.mod_assembler.client.impl;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class Tints {
    private Tints() {}

    // White, which leaves a texture's colors as they are, in Dear ImGui's packed form
    public static int opacity(float alpha) {
        return Math.round(alpha * 255.0F) << 24 | 0xFFFFFF;
    }
}
