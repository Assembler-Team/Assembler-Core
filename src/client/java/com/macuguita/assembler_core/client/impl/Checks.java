package com.macuguita.assembler_core.client.impl;

import org.jetbrains.annotations.ApiStatus;

/**
 * Input validation shared by the drawing classes.
 */
@ApiStatus.Internal
public final class Checks {
    private Checks() {}

    public static void requirePositive(float value, String name) {
        if (!(Float.isFinite(value) && value > 0.0F)) {
            throw new IllegalArgumentException(name + " must be finite and positive, was " + value);
        }
    }

    public static void requireNonNegative(float value, String name) {
        if (!(Float.isFinite(value) && value >= 0.0F)) {
            throw new IllegalArgumentException(name + " must be finite and not negative, was " + value);
        }
    }

    public static void requireFinite(float value, String name) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite, was " + value);
        }
    }

    public static void requireOpacity(float alpha) {
        if (!(alpha >= 0.0F && alpha <= 1.0F)) {
            throw new IllegalArgumentException("Opacity must be from 0 to 1, was " + alpha);
        }
    }
}
