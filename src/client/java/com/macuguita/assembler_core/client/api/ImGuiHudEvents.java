package com.macuguita.assembler_core.client.api;

import java.util.function.Function;

import dev.yumi.commons.event.Event;
import dev.yumi.commons.event.EventManager;

/**
 * Events for drawing Dear ImGui on top of the game while it is being played, as a heads-up display.
 *
 * <p>The HUD is drawn while the player is in a world, no screen is open, nothing like a resource reload covers the
 * game and the HUD is not hidden with F1. It receives no input: the mouse and keyboard keep controlling the game, so
 * react to the player with Minecraft key bindings. For an interface used with the mouse, use an {@link ImGuiScreen}.
 *
 * <p>Usage:
 * <pre>
 * 1. once, during client initialization: ImGuiHudEvents.RENDER.register(listener)
 * 2. in the listener, return early while there is nothing to show (listeners cannot be removed)
 * 3. place a window with ImGui.setNextWindowPos, relative to ImGui.getIO().getDisplaySizeX() and Y
 * 4. if ImGui.begin("Unique name", ImGuiWindowFlags.NoDecoration | NoInputs | NoSavedSettings):
 *        submit widgets
 * 5. ImGui.end()
 * </pre>
 *
 * <p>All listeners share one ImGui frame, so windows need unique names. Positions and sizes are in window
 * coordinates, not affected by Minecraft's GUI scale. The HUD is drawn on top of everything Minecraft renders,
 * including its own HUD, chat messages and the debug overlay. Use {@link #BACKGROUND}, {@link #DEFAULT} and
 * {@link #FOREGROUND} (or your own phases ordered with {@link Event#addPhaseOrdering}) to layer HUD elements reliably.
 */
public final class ImGuiHudEvents {
    /** Phase drawn first, behind ordinary HUD elements, for full-screen overlays and vignettes. */
    public static final String BACKGROUND = "assembler_core:background";
    /** The default phase, used by {@link Event#register(Object)}, for dialogs and HUD panels. */
    public static final String DEFAULT = "default";
    /** Phase drawn last, over ordinary HUD elements, for popups, toasts and debug overlays. */
    public static final String FOREGROUND = "assembler_core:foreground";

    private static final EventManager<String> EVENTS = new EventManager<>(DEFAULT, Function.identity());

    /**
     * Invoked every frame in which the HUD is drawn. Phases run in the order {@link #BACKGROUND}, {@link #DEFAULT},
     * {@link #FOREGROUND}; listeners within a phase run in registration order.
     */
    public static final Event<String, Render> RENDER = EVENTS.createWithPhases(
            Render.class,
            listeners -> partialTick -> {
                for (Render listener : listeners) {
                    listener.onRenderImGuiHud(partialTick);
                }
            },
            BACKGROUND, DEFAULT, FOREGROUND);

    private ImGuiHudEvents() {}

    /**
     * Listener of {@link #RENDER}.
     */
    @FunctionalInterface
    public interface Render {
        /**
         * Submits ImGui windows or draw list commands for the current frame.
         *
         * <p>Called on the render thread, inside an active ImGui frame. Do not call {@code ImGui.newFrame()} or
         * {@code ImGui.render()} from here.
         *
         * @param partialTick how far the frame is between the previous client tick and the next one, from 0 to 1, for
         *                    animating things that only change every tick
         */
        void onRenderImGuiHud(float partialTick);
    }
}
