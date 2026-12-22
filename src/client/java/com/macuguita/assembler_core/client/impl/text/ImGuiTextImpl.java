package com.macuguita.assembler_core.client.impl.text;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.render.RenderAtlas;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.ApiStatus;

/**
 * Each line is painted on its own, at the resolution it is shown in, and kept by {@link TextCache} unless it is to
 * be redrawn every frame.
 */
@ApiStatus.Internal
public record ImGuiTextImpl(FormattedText text, int color, float alpha, float scale, float zoom, float wrapWidth,
        float scrollWidth, float lineHeight, boolean shadow, boolean centering, boolean redrawing)
        implements ImGuiText {
    // Room around a line, in font pixels, for glyphs reaching past it: italics, tall fonts and icons
    private static final int OVERFLOW = 6;
    private static final int FONT_LINE_HEIGHT = 9;
    private static final int OPAQUE = 0xFF000000;

    public static ImGuiText of(FormattedText text) {
        return new ImGuiTextImpl(text, Tints.WHITE, 1.0F, 1.0F, 1.0F, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY,
                FONT_LINE_HEIGHT, false, false, false);
    }

    @Override
    public ImGuiText withShadow() {
        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight, true, centering,
                redrawing);
    }

    @Override
    public ImGuiText withColor(int rgb) {
        return new ImGuiTextImpl(text, rgb & Tints.WHITE, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight,
                shadow, centering, redrawing);
    }

    @Override
    public ImGuiText withAlpha(float alpha) {
        Checks.requireOpacity(alpha);

        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight, shadow, centering,
                redrawing);
    }

    @Override
    public ImGuiText withScale(float scale) {
        Checks.requirePositive(scale, "Text scale");

        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight, shadow, centering,
                redrawing);
    }

    @Override
    public ImGuiText withZoom(float zoom) {
        Checks.requirePositive(zoom, "Text zoom");

        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight, shadow, centering,
                redrawing);
    }

    @Override
    public ImGuiText wrapped(float width) {
        Checks.requirePositive(width, "Wrapping width");

        return new ImGuiTextImpl(text, color, alpha, scale, zoom, width, Float.POSITIVE_INFINITY, lineHeight, shadow,
                centering, redrawing);
    }

    @Override
    public ImGuiText scrolling(float width) {
        Checks.requirePositive(width, "Scrolling width");

        return new ImGuiTextImpl(text, color, alpha, scale, zoom, Float.POSITIVE_INFINITY, width, lineHeight, shadow,
                centering, redrawing);
    }

    @Override
    public ImGuiText centered() {
        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight, shadow, true,
                redrawing);
    }

    @Override
    public ImGuiText withLineHeight(float guiUnits) {
        Checks.requirePositive(guiUnits, "Line height");

        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, guiUnits, shadow, centering,
                redrawing);
    }

    @Override
    public ImGuiText redrawnEveryFrame() {
        return new ImGuiTextImpl(text, color, alpha, scale, zoom, wrapWidth, scrollWidth, lineHeight, shadow, centering,
                true);
    }

    @Override
    public int lineCount() {
        ImGuiBackend.requireFrame();

        return lines().size();
    }

    @Override
    public float width() {
        ImGuiBackend.requireFrame();

        return Math.min(widest(lines()) * displayUnit(), scrollWidth);
    }

    @Override
    public float height() {
        return lineCount() * lineHeight * displayUnit();
    }

    @Override
    public void submit() {
        ImGuiBackend.requireFrame();

        List<FormattedCharSequence> lines = lines();
        int widest = widest(lines);
        float display = displayUnit();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy(Math.min(widest * display, scrollWidth), lines.size() * lineHeight * display);

        // Text scrolled out of view is not worth rendering
        if (ImGui.isItemVisible()) draw(ImGui.getWindowDrawList(), x, y, lines, widest);
    }

    @Override
    public void draw(ImDrawList drawList, float x, float y) {
        Objects.requireNonNull(drawList, "drawList");
        ImGuiBackend.requireFrame();

        List<FormattedCharSequence> lines = lines();
        draw(drawList, x, y, lines, widest(lines));
    }

    private void draw(ImDrawList drawList, float x, float y, List<FormattedCharSequence> lines, int widest) {
        // Fully transparent
        if (alpha <= 0.0F) return;

        Font font = Minecraft.getInstance().font;
        float rasterUnit = unit();
        float display = displayUnit();
        float contentWidth = widest * display;
        boolean clipped = !Float.isInfinite(scrollWidth) && contentWidth > scrollWidth;
        float drawX = x;

        if (clipped) {
            float verticalPad = OVERFLOW * display;
            float totalHeight = lines.size() * lineHeight * display;
            drawList.pushClipRect(x, y - verticalPad, x + scrollWidth, y + totalHeight + verticalPad, true);
            drawX -= scrollOffset((contentWidth - scrollWidth) / GuiScales.guiPixel()) * GuiScales.guiPixel();
        }

        try {
            float framebufferScale = GuiScales.framebufferScale();
            float pixelsPerFontPixel = rasterUnit * framebufferScale;
            int tint = Tints.opacity(alpha);

            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get(i);
                int lineWidth = font.width(line);

                if (lineWidth == 0) continue;

                int width = (int) Math.ceil((lineWidth + OVERFLOW * 2) * pixelsPerFontPixel);
                int height = (int) Math.ceil((FONT_LINE_HEIGHT + OVERFLOW * 2) * pixelsPerFontPixel);
                RenderAtlas.Painter painter = canvas -> paint(canvas, line, pixelsPerFontPixel);
                Optional<ImGuiTexture> slot = redrawing
                        ? RenderAtlas.queue(width, height, painter)
                        : TextCache.request(line, new TextCache.Look(color, shadow, pixelsPerFontPixel), width,
                                height, painter);

                if (slot.isEmpty()) continue;

                float offset = centering && !clipped ? (widest - lineWidth) / 2.0F : 0.0F;
                float rawLeft = drawX + (offset - OVERFLOW) * display;
                float rawTop = y + (i * lineHeight - OVERFLOW) * display;
                // Starting on a whole pixel keeps unzoomed pixel fonts sharp; smooth zooming stays subpixel
                float left = zoom == 1.0F ? Math.round(rawLeft * framebufferScale) / framebufferScale : rawLeft;
                float top = zoom == 1.0F ? Math.round(rawTop * framebufferScale) / framebufferScale : rawTop;
                slot.get().draw(drawList, left, top, width / framebufferScale * zoom,
                        height / framebufferScale * zoom, tint);
            }
        } finally {
            if (clipped) drawList.popClipRect();
        }
    }

    // Eases in and out at both ends like Minecraft's scrolling button labels, and longer overflows take longer
    private static float scrollOffset(float overflowGuiUnits) {
        double seconds = System.nanoTime() / 1.0e9;
        double period = Math.max(overflowGuiUnits * 0.5, 3.0);
        double phase = Math.sin(Math.PI / 2.0 * Math.cos(Math.PI * 2.0 * seconds / period)) / 2.0 + 0.5;

        return Mth.lerp((float) phase, 0.0F, overflowGuiUnits);
    }

    // The length of one rasterized font pixel in ImGui coordinates
    private float unit() {
        return GuiScales.guiPixel() * scale;
    }

    // The displayed length of one font pixel in ImGui coordinates, including GPU zoom
    private float displayUnit() {
        return unit() * zoom;
    }

    private List<FormattedCharSequence> lines() {
        int limit = Float.isInfinite(wrapWidth) ? Integer.MAX_VALUE : Math.max(1, (int) (wrapWidth / displayUnit()));

        return Minecraft.getInstance().font.split(text, limit);
    }

    private static int widest(List<FormattedCharSequence> lines) {
        int widest = 0;

        for (FormattedCharSequence line : lines) {
            widest = Math.max(widest, Minecraft.getInstance().font.width(line));
        }

        return widest;
    }

    //? if >=26.1 {
    /*private void paint(RenderAtlas.Canvas canvas, FormattedCharSequence line, float pixelsPerFontPixel) {
        canvas.pose().translate(canvas.x() + OVERFLOW * pixelsPerFontPixel, canvas.y() + OVERFLOW * pixelsPerFontPixel,
                0.0F);
        canvas.pose().scale(pixelsPerFontPixel, pixelsPerFontPixel, pixelsPerFontPixel);
        canvas.submits().submitText(canvas.pose(), 0.0F, 0.0F, line, shadow,
                Font.DisplayMode.NORMAL, RenderAtlas.FULL_BRIGHT, OPAQUE | color, 0, 0);
    }
    *///?} else {
    private void paint(RenderAtlas.Canvas canvas, FormattedCharSequence line, float pixelsPerFontPixel) {
        canvas.graphics().pose().translate(canvas.x() + OVERFLOW * pixelsPerFontPixel,
                canvas.y() + OVERFLOW * pixelsPerFontPixel, 0.0F);
        canvas.graphics().pose().scale(pixelsPerFontPixel, pixelsPerFontPixel, 1.0F);
        canvas.graphics().drawString(Minecraft.getInstance().font, line, 0, 0, OPAQUE | color, shadow);
    }
    //?}
}
