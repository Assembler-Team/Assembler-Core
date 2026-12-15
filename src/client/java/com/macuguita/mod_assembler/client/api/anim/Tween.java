package com.macuguita.mod_assembler.client.api.anim;

import java.util.Objects;

import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import imgui.ImGui;
import org.jetbrains.annotations.Contract;

/**
 * A timed transition from one number to another over a fixed duration, shaped by an {@link Easing}, for opening
 * animations, morphing panels, sliding popups and staggered motion.
 *
 * <p>Usage, in a screen or HUD state field:
 * <pre>
 * 1. create once: Tween open = Tween.of(0.0F, 1.0F, 0.32F, Easing.QUINT_OUT)
 * 2. every frame: float alpha = open.update()
 * 3. to play backwards (for example when closing): open.reverse()
 * </pre>
 *
 * <p>A newly created tween starts running from 0. Calling {@link #reverse()} plays back from the current progress
 * along the same curve, so interrupting an opening animation mid-flight shrinks back smoothly without jumping.
 */
public final class Tween {
    private static final float MAX_STEP_SECONDS = 0.1F;

    private float from;
    private float to;
    private final float duration;
    private final Easing easing;
    private float delay;
    private float elapsed;
    private boolean reversed;

    private Tween(float from, float to, float duration, Easing easing) {
        this.from = from;
        this.to = to;
        this.duration = duration;
        this.easing = easing;
    }

    /**
     * Creates a tween that starts immediately at {@code from} and moves toward {@code to}.
     *
     * @param from            the value at progress 0
     * @param to              the value at progress 1
     * @param durationSeconds how long the transition takes in seconds
     * @param easing          how progress is shaped
     * @return the tween
     * @throws IllegalArgumentException if {@code from} or {@code to} is not finite, or {@code durationSeconds} is not
     *                                  positive
     */
    @Contract(value = "_, _, _, _ -> new", pure = true)
    public static Tween of(float from, float to, float durationSeconds, Easing easing) {
        Checks.requireFinite(from, "Start value");
        Checks.requireFinite(to, "End value");
        Checks.requirePositive(durationSeconds, "Duration");
        Objects.requireNonNull(easing, "easing");

        return new Tween(from, to, durationSeconds, easing);
    }

    /**
     * Delays the start of this tween, useful for staggered animations. Resets the tween to the start of the delay.
     *
     * @param delaySeconds seconds to wait before progress begins advancing
     * @return this tween
     * @throws IllegalArgumentException if {@code delaySeconds} is negative or not finite
     */
    @Contract(value = "_ -> this", mutates = "this")
    public Tween withDelay(float delaySeconds) {
        Checks.requireFinite(delaySeconds, "Delay");

        if (delaySeconds < 0.0F) throw new IllegalArgumentException("Delay must not be negative, was " + delaySeconds);

        this.delay = delaySeconds;
        this.elapsed = -delaySeconds;
        this.reversed = false;
        return this;
    }

    /**
     * Updates the endpoints without changing the current progress, for example when a panel's layout resizes while it
     * is opening.
     *
     * @param from the value at progress 0
     * @param to   the value at progress 1
     * @throws IllegalArgumentException if {@code from} or {@code to} is not finite
     */
    @Contract(mutates = "this")
    public void setBounds(float from, float to) {
        Checks.requireFinite(from, "Start value");
        Checks.requireFinite(to, "End value");

        this.from = from;
        this.to = to;
    }

    /**
     * {@return the value at progress 0}
     */
    @Contract(pure = true)
    public float from() {
        return from;
    }

    /**
     * {@return the value at progress 1}
     */
    @Contract(pure = true)
    public float to() {
        return to;
    }

    /**
     * {@return the duration in seconds, excluding any delay}
     */
    @Contract(pure = true)
    public float duration() {
        return duration;
    }

    /**
     * {@return whether the tween is currently playing backwards toward {@link #from()}}
     */
    @Contract(pure = true)
    public boolean isReversed() {
        return reversed;
    }

    /**
     * {@return the raw linear progress, clamped from 0 to 1}
     */
    @Contract(pure = true)
    public float progress() {
        if (elapsed <= 0.0F) return 0.0F;
        if (elapsed >= duration) return 1.0F;

        return elapsed / duration;
    }

    /**
     * {@return the eased progress, {@code easing.apply(progress())}}
     */
    @Contract(pure = true)
    public float easedProgress() {
        return easing.apply(progress());
    }

    /**
     * {@return the current interpolated value}
     */
    @Contract(pure = true)
    public float value() {
        return from + (to - from) * easedProgress();
    }

    /**
     * {@return whether the tween has reached its active end (1 when forward, 0 when reversed)}
     */
    @Contract(pure = true)
    public boolean isFinished() {
        return reversed ? elapsed <= 0.0F : elapsed >= duration;
    }

    /**
     * {@return whether the tween is still advancing}
     */
    @Contract(pure = true)
    public boolean isRunning() {
        return !isFinished();
    }

    /**
     * Restarts forward from the beginning (including any configured delay).
     */
    @Contract(mutates = "this")
    public void restart() {
        elapsed = -delay;
        reversed = false;
    }

    /**
     * Starts or resumes playing forward from the current progress.
     */
    @Contract(mutates = "this")
    public void playForward() {
        if (elapsed < 0.0F && reversed) elapsed = 0.0F;

        reversed = false;
    }

    /**
     * Starts or resumes playing backwards from the current progress toward {@link #from()}.
     */
    @Contract(mutates = "this")
    public void playBackward() {
        if (elapsed < 0.0F) elapsed = 0.0F;

        reversed = true;
    }

    /**
     * Flips the direction of playback from the current progress.
     */
    @Contract(mutates = "this")
    public void reverse() {
        if (reversed) {
            playForward();
        } else {
            playBackward();
        }
    }

    /**
     * Jumps immediately to the active end of the tween.
     */
    @Contract(mutates = "this")
    public void finish() {
        elapsed = reversed ? 0.0F : duration;
    }

    /**
     * Advances using Dear ImGui's current frame delta time.
     *
     * @return the updated value
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(mutates = "this")
    public float update() {
        ImGuiBackend.requireFrame();

        return update(ImGui.getIO().getDeltaTime());
    }

    /**
     * Advances over the given elapsed time.
     *
     * @param deltaSeconds seconds elapsed since the last update
     * @return the updated value
     * @throws IllegalArgumentException if {@code deltaSeconds} is not finite or is negative
     */
    @Contract(mutates = "this")
    public float update(float deltaSeconds) {
        Checks.requireFinite(deltaSeconds, "Delta seconds");

        if (deltaSeconds < 0.0F) {
            throw new IllegalArgumentException("Delta seconds must not be negative, was " + deltaSeconds);
        }

        float dt = Math.min(MAX_STEP_SECONDS, deltaSeconds);

        if (reversed) {
            elapsed = Math.max(0.0F, elapsed - dt);
        } else {
            elapsed = Math.min(duration, elapsed + dt);
        }

        return value();
    }
}
