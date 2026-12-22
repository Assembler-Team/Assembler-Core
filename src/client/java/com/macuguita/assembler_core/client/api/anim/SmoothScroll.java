package com.macuguita.assembler_core.client.api.anim;

import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiHoveredFlags;
import org.jetbrains.annotations.Contract;

/**
 * Smooth, exponentially damped vertical scrolling for a Dear ImGui window or child region.
 *
 * <p>Dear ImGui's built-in mouse-wheel scrolling jumps in discrete steps. Pass
 * {@link com.macuguita.imgui.flag.ImGuiWindowFlags#NoScrollWithMouse} to the scrollable window or child, then call {@link #apply()}
 * inside it every frame so wheel input eases smoothly while dragging the scrollbar thumb stays immediate.
 *
 * <p>Usage:
 * <pre>
 * 1. keep one instance per scrollable area: SmoothScroll scroll = SmoothScroll.create()
 * 2. inside renderImGui():
 *        if ImGui.beginChild("list", width, height, false, ImGuiWindowFlags.NoScrollWithMouse):
 *            scroll.apply()
 *            submit list items
 *        ImGui.endChild()
 * </pre>
 */
public final class SmoothScroll {
    private static final float DEFAULT_SPEED = 18.0F;
    private static final float DEFAULT_STEP_GUI_UNITS = 28.0F;
    private static final float SNAP = 0.5F;
    private static final float EXTERNAL_DRAG_EPSILON = 0.75F;

    private final AnimatedFloat position;
    private float stepGuiUnits = DEFAULT_STEP_GUI_UNITS;
    private float lastApplied;
    private boolean initialized;

    private SmoothScroll(float speed) {
        this.position = AnimatedFloat.of(0.0F, speed).withSnap(SNAP);
    }

    /**
     * Creates a smooth scroll controller with the default damping speed.
     *
     * @return the controller
     */
    @Contract(value = "-> new", pure = true)
    public static SmoothScroll create() {
        return new SmoothScroll(DEFAULT_SPEED);
    }

    /**
     * Creates a smooth scroll controller with a custom damping speed.
     *
     * @param speed how fast the scroll approaches its target, in inverse seconds
     * @return the controller
     * @throws IllegalArgumentException if {@code speed} is not positive
     */
    @Contract(value = "_ -> new", pure = true)
    public static SmoothScroll of(float speed) {
        Checks.requirePositive(speed, "Speed");

        return new SmoothScroll(speed);
    }

    /**
     * Sets how far one mouse-wheel notch scrolls, in Minecraft GUI units. The default is 28.
     *
     * @param guiUnits distance per wheel notch in GUI units
     * @return this controller
     * @throws IllegalArgumentException if {@code guiUnits} is not positive
     */
    @Contract(value = "_ -> this", mutates = "this")
    public SmoothScroll withStep(float guiUnits) {
        Checks.requirePositive(guiUnits, "Scroll step");

        stepGuiUnits = guiUnits;
        return this;
    }

    /**
     * {@return the current smoothed scroll position in ImGui coordinates}
     */
    @Contract(pure = true)
    public float scrollY() {
        return position.value();
    }

    /**
     * {@return the target scroll position in ImGui coordinates}
     */
    @Contract(pure = true)
    public float targetScrollY() {
        return position.target();
    }

    /**
     * Adds an offset to the target scroll position, in ImGui coordinates.
     *
     * @param delta positive scrolls down, negative scrolls up
     * @throws IllegalArgumentException if {@code delta} is not finite
     */
    @Contract(mutates = "this")
    public void scrollBy(float delta) {
        Checks.requireFinite(delta, "Scroll delta");

        position.setTarget(position.target() + delta);
    }

    /**
     * Smoothly scrolls to a target position, in ImGui coordinates.
     *
     * @param scrollY the target vertical offset
     * @throws IllegalArgumentException if {@code scrollY} is not finite
     */
    @Contract(mutates = "this")
    public void scrollTo(float scrollY) {
        Checks.requireFinite(scrollY, "Scroll position");

        position.setTarget(Math.max(0.0F, scrollY));
    }

    /**
     * Jumps immediately to a scroll position without animation.
     *
     * @param scrollY the vertical offset in ImGui coordinates
     * @throws IllegalArgumentException if {@code scrollY} is not finite
     */
    @Contract(mutates = "this")
    public void jumpTo(float scrollY) {
        Checks.requireFinite(scrollY, "Scroll position");

        float clamped = Math.max(0.0F, scrollY);
        position.jumpTo(clamped);
        lastApplied = clamped;
        initialized = true;
    }

    /**
     * Jumps back to the top without animation.
     */
    @Contract(mutates = "this")
    public void reset() {
        jumpTo(0.0F);
    }

    /**
     * Reads wheel input when the current window is hovered, syncs with manual scrollbar drags, damps the scroll
     * position and applies it to the current Dear ImGui window. Call once per frame inside the scrollable window.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public void apply() {
        ImGuiBackend.requireFrame();

        float current = ImGui.getScrollY();
        float maxScroll = Math.max(0.0F, ImGui.getScrollMaxY());

        if (!initialized) {
            position.jumpTo(current);
            lastApplied = current;
            initialized = true;
        } else if (Math.abs(current - lastApplied) > EXTERNAL_DRAG_EPSILON) {
            // The user dragged the scrollbar thumb or ImGui scrolled to a widget: follow it immediately
            position.jumpTo(current);
        }

        if (maxScroll > 0.0F && ImGui.isWindowHovered(ImGuiHoveredFlags.ChildWindows)) {
            float wheel = ImGui.getIO().getMouseWheel();

            if (wheel != 0.0F) {
                position.setTarget(position.target() - wheel * ImGuiScaling.toImGui(stepGuiUnits));
            }
        }

        float clampedTarget = Math.max(0.0F, Math.min(maxScroll, position.target()));
        position.setTarget(clampedTarget);

        if (position.value() > maxScroll) position.jumpTo(maxScroll);

        float next = Math.max(0.0F, Math.min(maxScroll, position.update()));
        ImGui.setScrollY(next);
        lastApplied = next;
    }
}
