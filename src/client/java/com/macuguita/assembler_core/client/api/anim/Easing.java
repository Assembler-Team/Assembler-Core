package com.macuguita.assembler_core.client.api.anim;

import org.jetbrains.annotations.Contract;

/**
 * Shapes the progress of a {@link Tween}, turning a linear fraction from 0 to 1 into a curve that accelerates, slows
 * down or both.
 *
 * <p>Standard curves are provided as constants; any lambda {@code progress -> ...} works as a custom curve.
 */
@FunctionalInterface
public interface Easing {
    /** Constant speed from start to finish. */
    Easing LINEAR = progress -> progress;

    /** Starts slowly and accelerates quadratically. */
    Easing QUAD_IN = progress -> progress * progress;

    /** Starts quickly and settles quadratically. */
    Easing QUAD_OUT = progress -> {
        float inverse = 1.0F - progress;

        return 1.0F - inverse * inverse;
    };

    /** Accelerates for the first half and decelerates for the second, quadratically. */
    Easing QUAD_IN_OUT = progress -> {
        if (progress < 0.5F) return 2.0F * progress * progress;

        float inverse = -2.0F * progress + 2.0F;

        return 1.0F - inverse * inverse / 2.0F;
    };

    /** Starts slowly and accelerates cubically. */
    Easing CUBIC_IN = progress -> progress * progress * progress;

    /** Starts quickly and settles cubically. */
    Easing CUBIC_OUT = progress -> {
        float inverse = 1.0F - progress;

        return 1.0F - inverse * inverse * inverse;
    };

    /** Accelerates for the first half and decelerates for the second, cubically. */
    Easing CUBIC_IN_OUT = progress -> {
        if (progress < 0.5F) return 4.0F * progress * progress * progress;

        float inverse = -2.0F * progress + 2.0F;

        return 1.0F - inverse * inverse * inverse / 2.0F;
    };

    /** Starts very slowly and accelerates sharply. */
    Easing QUINT_IN = progress -> {
        float square = progress * progress;

        return square * square * progress;
    };

    /** Leaves quickly and settles softly. */
    Easing QUINT_OUT = progress -> {
        float inverse = 1.0F - progress;
        float square = inverse * inverse;

        return 1.0F - square * square * inverse;
    };

    /** Accelerates sharply into the middle and settles softly at the end. */
    Easing QUINT_IN_OUT = progress -> {
        if (progress < 0.5F) {
            float square = progress * progress;

            return 16.0F * square * square * progress;
        }

        float inverse = -2.0F * progress + 2.0F;
        float square = inverse * inverse;

        return 1.0F - square * square * inverse / 2.0F;
    };

    /** Smooth sinusoidal acceleration and deceleration. */
    Easing SINE_IN_OUT = progress -> (float) (-(Math.cos(Math.PI * progress) - 1.0) / 2.0);

    /**
     * Evaluates the curve.
     *
     * @param progress the linear progress, from 0 to 1
     * @return the shaped value, usually 0 at 0 and 1 at 1
     */
    @Contract(pure = true)
    float apply(float progress);
}
