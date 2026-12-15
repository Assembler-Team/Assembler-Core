package com.macuguita.mod_assembler.client.api.anim;

import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import imgui.ImGui;
import org.jetbrains.annotations.Contract;

/**
 * A number that moves smoothly toward a target using frame-rate-independent exponential damping, for sliding drawers,
 * hover transitions, smooth scrolling and smooth zooming.
 *
 * <p>Usage, in a screen or HUD state field:
 * <pre>
 * 1. create once: AnimatedFloat drawer = AnimatedFloat.of(0.0F, 16.0F)
 * 2. every frame: drawer.setTarget(open ? 1.0F : 0.0F)
 * 3. advance it: float shown = drawer.update()
 * 4. lay out widgets or draw using shown
 * </pre>
 *
 * <p>Higher speeds reach the target sooner; values around 12 to 20 feel snappy for UI motion. Frame steps are clamped
 * so a lag spike never teleports the motion past its target.
 */
public final class AnimatedFloat {
    private static final float MAX_STEP_SECONDS = 0.1F;
    private static final float DEFAULT_SNAP = 0.005F;

    private float value;
    private float target;
    private float speed;
    private float snap = DEFAULT_SNAP;

    private AnimatedFloat(float initial, float speed) {
        this.value = initial;
        this.target = initial;
        this.speed = speed;
    }

    /**
     * Creates a value resting at {@code initial}.
     *
     * @param initial the starting value and target
     * @param speed   how fast the value approaches its target, in inverse seconds; higher is faster
     * @return the animated value
     * @throws IllegalArgumentException if {@code initial} is not finite or {@code speed} is not positive
     */
    @Contract(value = "_, _ -> new", pure = true)
    public static AnimatedFloat of(float initial, float speed) {
        Checks.requireFinite(initial, "Initial value");
        Checks.requirePositive(speed, "Speed");

        return new AnimatedFloat(initial, speed);
    }

    /**
     * Sets how close to the target the value must get before snapping to it. The default is {@code 0.005}.
     *
     * @param threshold the non-negative snap distance; 0 disables snapping
     * @return this instance
     * @throws IllegalArgumentException if {@code threshold} is negative or not finite
     */
    @Contract(value = "_ -> this", mutates = "this")
    public AnimatedFloat withSnap(float threshold) {
        Checks.requireFinite(threshold, "Snap threshold");

        if (threshold < 0.0F) throw new IllegalArgumentException("Snap threshold must not be negative, was " + threshold);

        snap = threshold;
        return this;
    }

    /**
     * {@return the current value}
     */
    @Contract(pure = true)
    public float value() {
        return value;
    }

    /**
     * {@return the target value being approached}
     */
    @Contract(pure = true)
    public float target() {
        return target;
    }

    /**
     * {@return the damping speed in inverse seconds}
     */
    @Contract(pure = true)
    public float speed() {
        return speed;
    }

    /**
     * {@return whether the value has reached its target}
     */
    @Contract(pure = true)
    public boolean isSettled() {
        return value == target;
    }

    /**
     * Changes the damping speed.
     *
     * @param speed the new speed, in inverse seconds
     * @throws IllegalArgumentException if {@code speed} is not positive
     */
    @Contract(mutates = "this")
    public void setSpeed(float speed) {
        Checks.requirePositive(speed, "Speed");

        this.speed = speed;
    }

    /**
     * Sets the target to approach on subsequent {@link #update()} calls.
     *
     * @param target the new target
     * @throws IllegalArgumentException if {@code target} is not finite
     */
    @Contract(mutates = "this")
    public void setTarget(float target) {
        Checks.requireFinite(target, "Target");

        this.target = target;
    }

    /**
     * Moves both the current value and the target immediately without animation.
     *
     * @param value the new value
     * @throws IllegalArgumentException if {@code value} is not finite
     */
    @Contract(mutates = "this")
    public void jumpTo(float value) {
        Checks.requireFinite(value, "Value");

        this.value = value;
        this.target = value;
    }

    /**
     * Advances toward the target using Dear ImGui's current frame delta time.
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
     * Advances linearly toward the target over the given elapsed time.
     *
     * @param deltaSeconds seconds elapsed since the last update
     * @return the updated value
     * @throws IllegalArgumentException if {@code deltaSeconds} is not finite or is negative
     */
    @Contract(mutates = "this")
    public float update(float deltaSeconds) {
        float dt = clampedDelta(deltaSeconds);

        if (value == target || dt == 0.0F) return value;

        float blend = 1.0F - (float) Math.exp(-dt * speed);
        float next = value + (target - value) * blend;

        if (Math.abs(target - next) <= snap) {
            value = target;
        } else {
            value = next;
        }

        return value;
    }

    /**
     * Advances logarithmically toward the target using Dear ImGui's current frame delta time, so zoom factors feel
     * equally fast when zooming in and out. Both the current value and the target must be positive.
     *
     * @return the updated value
     * @throws IllegalStateException if called outside an ImGui frame, or if the current value or target is not positive
     */
    @Contract(mutates = "this")
    public float updateLog() {
        ImGuiBackend.requireFrame();

        return updateLog(ImGui.getIO().getDeltaTime());
    }

    /**
     * Advances logarithmically toward the target over the given elapsed time. Both the current value and the target
     * must be positive.
     *
     * @param deltaSeconds seconds elapsed since the last update
     * @return the updated value
     * @throws IllegalArgumentException if {@code deltaSeconds} is not finite or is negative
     * @throws IllegalStateException    if the current value or target is not positive
     */
    @Contract(mutates = "this")
    public float updateLog(float deltaSeconds) {
        float dt = clampedDelta(deltaSeconds);

        if (!(value > 0.0F && target > 0.0F)) {
            throw new IllegalStateException("Logarithmic damping requires positive value and target, were "
                    + value + " and " + target);
        }

        if (value == target || dt == 0.0F) return value;

        float blend = 1.0F - (float) Math.exp(-dt * speed);
        double logCurrent = Math.log(value);
        double logTarget = Math.log(target);
        float next = (float) Math.exp(logCurrent + (logTarget - logCurrent) * blend);

        if (Math.abs(target - next) <= snap) {
            value = target;
        } else {
            value = next;
        }

        return value;
    }

    private static float clampedDelta(float deltaSeconds) {
        Checks.requireFinite(deltaSeconds, "Delta seconds");

        if (deltaSeconds < 0.0F) {
            throw new IllegalArgumentException("Delta seconds must not be negative, was " + deltaSeconds);
        }

        return Math.min(MAX_STEP_SECONDS, deltaSeconds);
    }
}
