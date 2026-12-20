package com.macuguita.assembler_core.client.api;

import java.util.function.Function;

import dev.yumi.commons.event.Event;
import dev.yumi.commons.event.EventManager;
import net.minecraft.client.gui.screens.Screen;

/**
 * Events for drawing Dear ImGui on top of screens that are not an {@link ImGuiScreen}, such as Minecraft's own or those
 * of other mods, for example to put a debugging window over them.
 *
 * <p>While Dear ImGui draws something over a screen, it receives mouse, keyboard and character input, and the screen
 * does not receive what Dear ImGui uses: clicks and scrolling over its windows, and keys while one of its text fields
 * is being edited or a widget is being dragged. Everything else reaches the screen as usual. The screen still sees where
 * the mouse is, so it may highlight what lies under a window. While nothing is drawn, screens are left alone.
 *
 * <p>Usage:
 * <pre>
 * 1. once, during client initialization: ImGuiScreenEvents.RENDER.register(listener)
 * 2. in the listener, return early unless the screen is one to draw over (listeners cannot be removed)
 * 3. if ImGui.begin("Unique name"):
 *        submit widgets, reading and changing the screen as wanted
 * 4. ImGui.end()
 * </pre>
 *
 * <p>All listeners share one ImGui frame, so windows need unique names. Positions and sizes are in window
 * coordinates, not affected by Minecraft's GUI scale. ImGui is drawn on top of everything Minecraft renders. Widgets
 * look as Dear ImGui's own unless a theme is pushed. Use {@link #BACKGROUND}, {@link #DEFAULT} and {@link #FOREGROUND}
 * (or custom phases ordered with {@link Event#addPhaseOrdering}) to layer overlays reliably.
 */
public final class ImGuiScreenEvents {
    /** Phase drawn first over the underlying Minecraft screen. */
    public static final String BACKGROUND = "assembler_core:background";
    /** The default phase, used by {@link Event#register(Object)}. */
    public static final String DEFAULT = "default";
    /** Phase drawn last, on top of other ImGui overlays. */
    public static final String FOREGROUND = "assembler_core:foreground";

    private static final EventManager<String> EVENTS = new EventManager<>(DEFAULT, Function.identity());

    /**
     * Invoked every frame in which a screen other than an {@link ImGuiScreen} is open and nothing like a resource
     * reload covers it. Phases run in the order {@link #BACKGROUND}, {@link #DEFAULT}, {@link #FOREGROUND}; listeners
     * within a phase run in registration order.
     */
    public static final Event<String, Render> RENDER = EVENTS.createWithPhases(
            Render.class,
            listeners -> (screen, partialTick) -> {
                for (Render listener : listeners) {
                    listener.onRenderImGuiOverScreen(screen, partialTick);
                }
            },
            BACKGROUND, DEFAULT, FOREGROUND);

    private ImGuiScreenEvents() {}

    /**
     * Listener of {@link #RENDER}.
     */
    @FunctionalInterface
    public interface Render {
        /**
         * Submits ImGui windows or draw list commands for the current frame.
         *
         * <p>Called on the render thread, inside an active ImGui frame, after Minecraft has rendered the screen. Do not
         * call {@code ImGui.newFrame()} or {@code ImGui.render()} from here.
         *
         * @param screen      the open screen
         * @param partialTick how far the frame is between the previous client tick and the next one, from 0 to 1, for
         *                    animating things that only change every tick
         */
        void onRenderImGuiOverScreen(Screen screen, float partialTick);
    }
}
