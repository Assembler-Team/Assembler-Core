package com.macuguita.mod_assembler.client.api.render;

import java.util.Objects;

import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.GuiScales;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import com.macuguita.mod_assembler.client.impl.render.GuiCanvas;
import imgui.ImDrawList;
import imgui.ImGui;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/**
 * Shows in Dear ImGui whatever you draw the way Minecraft's screens draw, such as a model that another mod renders into
 * its own screens.
 *
 * <p>The painter draws with Minecraft's own graphics object, which is {@code GuiGraphics} before Minecraft 26.1 and
 * {@code GuiGraphicsExtractor} from then on. It draws in GUI units, with the top left corner of the area at 0, 0, onto
 * nothing: what it leaves empty shows what is behind the image, and what it draws outside the area is cut off. The
 * result is only a picture, so clicks and hovering are for Dear ImGui to handle.
 *
 * <p>Usage, inside an ImGui frame, every frame:
 * <pre>
 * ImGuiCanvas.image(128, 128, (graphics, width, height) -&gt; graphics.fill(0, 0, width / 2, height / 2, 0xFFFF0000));
 * </pre>
 *
 * <p>The painter runs before the method that was given it returns. All methods must be called on the render thread.
 */
public final class ImGuiCanvas {
    private ImGuiCanvas() {}

    /**
     * Submits a widget showing what the painter draws.
     *
     * @param width   the width in ImGui coordinates, of which no more than the width of the window is shown
     * @param height  the height in ImGui coordinates, of which no more than the height of the window is shown
     * @param painter draws the picture; not called while the widget is out of view
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static void image(float width, float height, Painter painter) {
        requireArea(width, height, painter);
        ImGuiBackend.requireFrame();

        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy(width, height);

        if (ImGui.isItemVisible()) draw(ImGui.getWindowDrawList(), x, y, width, height, painter);
    }

    /**
     * Adds what the painter draws to a draw list, without submitting a widget.
     *
     * @param drawList the draw list to add to
     * @param x        the left edge in screen coordinates
     * @param y        the top edge in screen coordinates
     * @param width    the width in ImGui coordinates, of which no more than the width of the window is shown
     * @param height   the height in ImGui coordinates, of which no more than the height of the window is shown
     * @param painter  draws the picture
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static void draw(ImDrawList drawList, float x, float y, float width, float height, Painter painter) {
        Objects.requireNonNull(drawList, "drawList");
        requireArea(width, height, painter);
        ImGuiBackend.requireFrame();

        float shownWidth = Math.min(width, ImGui.getIO().getDisplaySizeX());
        float shownHeight = Math.min(height, ImGui.getIO().getDisplaySizeY());
        float framebufferScale = GuiScales.framebufferScale();

        GuiCanvas.paint(Math.round(shownWidth * framebufferScale), Math.round(shownHeight * framebufferScale), painter)
                .ifPresent(texture -> texture.draw(drawList, x, y, shownWidth, shownHeight));
    }

    private static void requireArea(float width, float height, Painter painter) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");
        Objects.requireNonNull(painter, "painter");
    }

    /**
     * Draws a picture.
     */
    @FunctionalInterface
    public interface Painter {
        /**
         * Draws the picture. Do not submit anything to Dear ImGui from here.
         *
         * @param graphics what to draw with
         * @param width    the width of the area in GUI units
         * @param height   the height of the area in GUI units
         */
        //? if >=26.1 {
        /*void paint(GuiGraphicsExtractor graphics, int width, int height);
        *///?} else {
        void paint(GuiGraphics graphics, int width, int height);
        //?}
    }
}
