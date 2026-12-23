package com.macuguita.assembler_core.client.impl.widget;

import java.util.HashMap;
import java.util.Map;

import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiHoveredFlags;
import com.macuguita.imgui.flag.ImGuiMouseButton;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.internal.ImGui;
import com.macuguita.imgui.internal.ImGuiWindow;
import com.macuguita.imgui.internal.ImRect;
import org.jetbrains.annotations.ApiStatus;

/**
 * The scrollbars of the Assembler look: a line one pixel wide with a small handle, 3 by 4 pixels, that moves along it.
 * Dear ImGui lays them out, but they are drawn and handled here: the handle is dragged with the mouse exactly, and the
 * mouse wheel and clicks on the line glide to where they go instead of jumping. {@link #hide} goes before a window or
 * child begins, {@link #unhide()} right after, and {@link #draw()} once it has begun.
 */
@ApiStatus.Internal
public final class Scrollbars {
    // Each as wide as the scrollbar, set by the Assembler themes' scrollbar size
    private static final float WIDTH = 3.0F;
    private static final float HANDLE_LENGTH = 4.0F;
    private static final int LINE = 0x8B8B8B;
    private static final int HANDLE = 0x5B5B5B;
    private static final int HANDLE_HOVERED = 0x4A4A4A;
    private static final int HANDLE_ACTIVE = 0x373737;
    private static final int[] HIDDEN_COLORS = {ImGuiCol.ScrollbarBg, ImGuiCol.ScrollbarGrab,
            ImGuiCol.ScrollbarGrabHovered, ImGuiCol.ScrollbarGrabActive};
    // How fast a glide closes in on where it goes, in inverse seconds: most of the way in about 0.13 s, eased out
    private static final float GLIDE_SPEED = 22.0F;
    // One notch of the mouse wheel, in GUI pixels, and at most this share of the view
    private static final float WHEEL_STEP = 28.0F;
    private static final float WHEEL_STEP_SHARE = 0.67F;
    // Farther than this from where the scroll was put, something else scrolled the window: follow it at once
    private static final float EXTERNAL_SCROLL = 1.5F;
    private static final int LIFETIME = 600;

    private enum Axis {
        HORIZONTAL(0),
        VERTICAL(1);

        private final int imGuiAxis;

        Axis(int imGuiAxis) {
            this.imGuiAxis = imGuiAxis;
        }
    }

    private enum WheelMode {
        GLIDE,
        DIRECT
    }

    // The window being begun, between hide and draw
    private static int beginKey;
    private static WheelMode beginWheel = WheelMode.DIRECT;
    // The scrollbar whose handle the mouse is dragging, where on the handle it holds it, and when it last moved it
    private static int dragged;
    private static float dragOffset;
    private static int lastDragFrame = -1;
    // A click taken from Dear ImGui before it could act on it, and in which window and frame
    private static int clickKey;
    private static int clickFrame = -1;
    // The innermost scrolling window under the mouse, last frame and so far this one: it gets the mouse wheel
    private static int wheelOwner;
    private static int nextWheelOwner;
    private static int wheelFrame = -1;
    private static final Map<Integer, Glide> GLIDES = new HashMap<>();
    // Where each vertical scrollbar was last drawn
    private static final Map<Integer, Bar> BARS = new HashMap<>();
    private static int lastPrune;

    private Scrollbars() {}

    /**
     * Prepares the window or child begun next, named {@code name} in the current ID stack: makes Dear ImGui's own
     * scrollbars invisible, until {@link #unhide()}, and takes a click on the scrollbar from it.
     *
     * @return the flags to begin it with: those given, and Dear ImGui's wheel turned off where it glides here instead.
     *         A window begun with {@code NoScrollWithMouse} already scrolls its own way, and is left to it
     */
    public static int hide(String name, int flags) {
        ImGuiBackend.requireFrame();

        int frame = ImGui.getFrameCount();
        beginKey = ImGui.getID(name);
        beginWheel = (flags & ImGuiWindowFlags.NoScrollWithMouse) == 0 ? WheelMode.GLIDE : WheelMode.DIRECT;
        Bar bar = BARS.get(beginKey);

        // Pressed on the line drawn last frame: Dear ImGui must not jump to it, as it would before this draws
        if (ImGui.isMouseClicked(ImGuiMouseButton.Left) && bar != null && bar.frame >= frame - 1) {
            float mouseX = ImGui.getMousePosX();
            float mouseY = ImGui.getMousePosY();

            if (bar.contains(mouseX, mouseY)) {
                ImGui.setActiveID(ImGui.getID(name + "##assembler_scrollbar"), ImGui.getCurrentWindow());
                clickKey = beginKey;
                clickFrame = frame;
            }
        }

        for (int color : HIDDEN_COLORS) {
            ImGui.pushStyleColor(color, 0);
        }

        return beginWheel == WheelMode.GLIDE ? flags | ImGuiWindowFlags.NoScrollWithMouse : flags;
    }

    public static void unhide() {
        ImGui.popStyleColor(HIDDEN_COLORS.length);
    }

    /** Draws and handles the scrollbars of the window just begun after {@link #hide}. */
    public static void draw() {
        ImGuiBackend.requireFrame();

        int frame = ImGui.getFrameCount();

        if (wheelFrame != frame) {
            wheelOwner = nextWheelOwner;
            nextWheelOwner = 0;
            wheelFrame = frame;
            prune(frame);
        }

        int key = beginKey;
        WheelMode wheel = beginWheel;
        ImGuiWindow window = ImGui.getCurrentWindow();

        if (window.getScrollbarY()) drawAxis(window, Axis.VERTICAL, key, wheel, frame);
        if (window.getScrollbarX()) drawAxis(window, Axis.HORIZONTAL, key, WheelMode.DIRECT, frame);
    }

    private static void drawAxis(ImGuiWindow window, Axis axis, int key, WheelMode wheelMode, int frame) {
        float pixel = GuiScales.guiPixel();
        ImRect bar = ImGui.getWindowScrollbarRect(window, axis.imGuiAxis);
        boolean vertical = axis == Axis.VERTICAL;
        float max = Math.max(0.0F, vertical ? ImGui.getScrollMaxY() : ImGui.getScrollMaxX());
        float scroll = vertical ? ImGui.getScrollY() : ImGui.getScrollX();
        float share = max > 0.0F ? Math.min(1.0F, Math.max(0.0F, scroll / max)) : 0.0F;
        int id = ImGui.getWindowScrollbarID(window, axis.imGuiAxis);

        // Whole pixels: the bar's column at the far side of its area, the line in its middle. The handle goes from
        // the very start of the line to its very end
        float width = WIDTH * pixel;
        float handleLength = HANDLE_LENGTH * pixel;
        float across = snap((vertical ? bar.max.x : bar.max.y) - width, pixel);
        float start = snap(vertical ? bar.min.y : bar.min.x, pixel);
        float end = snap(vertical ? bar.max.y : bar.max.x, pixel);
        float travel = Math.max(0.0F, end - start - handleLength);
        float mouse = vertical ? ImGui.getMousePosY() : ImGui.getMousePosX();
        float handleStart = start + snap(share * travel, pixel);
        boolean onHandle = mouse >= handleStart && mouse < handleStart + handleLength;
        Glide glide = null;

        if (vertical) {
            Bar recorded = BARS.computeIfAbsent(key, ignored -> new Bar());
            recorded.set(bar.min.x, bar.min.y, bar.max.x, bar.max.y, frame);

            if (max > 0.0F && ImGui.isWindowHovered(ImGuiHoveredFlags.ChildWindows)) nextWheelOwner = key;

            if (wheelMode == WheelMode.GLIDE) glide = glide(key, scroll, frame);
        }

        // A click on the scrollbar: on the handle it is dragged, elsewhere on the line the scroll goes there
        boolean taken = vertical && clickKey == key && clickFrame == frame;
        // Where Dear ImGui got the click first, the drag is taken from it as soon as it starts
        boolean fromImGui = dragged != id && ImGui.getActiveID() == id && ImGui.isMouseClicked(ImGuiMouseButton.Left);

        if (taken || fromImGui) {
            if (fromImGui) ImGui.clearActiveID();

            if (onHandle || glide == null) {
                // Where it was not taken, a click on the line drags with the handle centered on the mouse
                dragged = id;
                dragOffset = onHandle ? mouse - handleStart : handleLength / 2.0F;
            } else {
                float aimed = travel > 0.0F ? (mouse - handleLength / 2.0F - start) / travel : 0.0F;
                glide.target = Math.min(1.0F, Math.max(0.0F, aimed)) * max;
            }
        }

        if (dragged == id && (lastDragFrame != -1 && lastDragFrame < frame - 1
                || !ImGui.isMouseDown(ImGuiMouseButton.Left))) {
            dragged = 0;
        }

        boolean dragging = dragged == id;

        if (dragging) {
            lastDragFrame = frame;
            share = travel > 0.0F ? Math.min(1.0F, Math.max(0.0F, (mouse - dragOffset - start) / travel)) : 0.0F;
            float next = toScreenPixel(share * max);

            if (glide != null) {
                glide.value = next;
                glide.target = next;
                glide.applied = next;
            }

            if (vertical) {
                ImGui.setScrollY(window, next);
            } else {
                ImGui.setScrollX(window, next);
            }
        } else {
            if (dragged == 0) lastDragFrame = -1;

            if (glide != null) {
                if (wheelOwner == key && max > 0.0F) {
                    float wheel = ImGui.getIO().getMouseWheel();
                    float step = Math.min(WHEEL_STEP * pixel, WHEEL_STEP_SHARE * (end - start));

                    if (wheel != 0.0F) glide.target -= wheel * step;
                }

                glide.target = Math.min(max, Math.max(0.0F, glide.target));
                float dt = Math.max(0.0F, ImGui.getIO().getDeltaTime());
                glide.value += (glide.target - glide.value) * (1.0F - (float) Math.exp(-GLIDE_SPEED * dt));

                if (Math.abs(glide.target - glide.value) < 0.5F) glide.value = glide.target;

                glide.value = Math.min(max, Math.max(0.0F, glide.value));
                // Whole screen pixels, so that everything in the window moves together, a pixel at a time
                float shown = Math.min(max, toScreenPixel(glide.value));

                if (shown != scroll) ImGui.setScrollY(window, shown);

                glide.applied = shown;
            }
        }

        int handleColor;

        if (dragging || ImGui.getActiveID() == id) {
            handleColor = HANDLE_ACTIVE;
        } else if (ImGui.getHoveredID() == id) {
            handleColor = HANDLE_HOVERED;
        } else {
            handleColor = HANDLE;
        }

        handleStart = start + snap(share * travel, pixel);
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRect(bar.min.x - pixel, bar.min.y - pixel, bar.max.x + pixel, bar.max.y + pixel, false);

        if (vertical) {
            drawList.addRectFilled(across + pixel, start, across + 2.0F * pixel, end, Tints.of(LINE, 1.0F));
            drawList.addRectFilled(across, handleStart, across + width, handleStart + handleLength,
                    Tints.of(handleColor, 1.0F));
        } else {
            drawList.addRectFilled(start, across + pixel, end, across + 2.0F * pixel, Tints.of(LINE, 1.0F));
            drawList.addRectFilled(handleStart, across, handleStart + handleLength, across + width,
                    Tints.of(handleColor, 1.0F));
        }

        drawList.popClipRect();
    }

    // The glide of a window, which starts where the window is and follows it when something else scrolls it
    private static Glide glide(int key, float scroll, int frame) {
        Glide glide = GLIDES.get(key);

        if (glide == null || glide.lastFrame < frame - 1 || Math.abs(scroll - glide.applied) > EXTERNAL_SCROLL) {
            if (glide == null) {
                glide = new Glide();
                GLIDES.put(key, glide);
            }

            glide.value = scroll;
            glide.target = scroll;
            glide.applied = scroll;
        }

        glide.lastFrame = frame;

        return glide;
    }

    // Forgets the windows that have not been drawn for a while
    private static void prune(int frame) {
        if (frame - lastPrune < LIFETIME) return;

        lastPrune = frame;
        GLIDES.values().removeIf(glide -> frame - glide.lastFrame > LIFETIME);
        BARS.values().removeIf(bar -> frame - bar.frame > LIFETIME);
    }

    private static float toScreenPixel(float value) {
        float framebufferScale = GuiScales.framebufferScale();

        return Math.round(value * framebufferScale) / framebufferScale;
    }

    private static float snap(float value, float pixel) {
        return Math.round(value / pixel) * pixel;
    }

    private static final class Bar {
        private float left;
        private float top;
        private float right;
        private float bottom;
        private int frame;

        private void set(float left, float top, float right, float bottom, int frame) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.frame = frame;
        }

        private boolean contains(float x, float y) {
            return x >= left && x < right && y >= top && y < bottom;
        }
    }

    private static final class Glide {
        private float value;
        private float target;
        private float applied;
        private int lastFrame = -1;
    }
}
