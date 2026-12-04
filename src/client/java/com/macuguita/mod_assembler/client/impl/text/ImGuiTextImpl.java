package com.macuguita.mod_assembler.client.impl.text;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.macuguita.mod_assembler.client.api.render.ImGuiText;
import com.macuguita.mod_assembler.client.api.render.ImGuiTexture;
import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.GuiScales;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import com.macuguita.mod_assembler.client.impl.Tints;
import com.macuguita.mod_assembler.client.impl.render.ImGuiRenderAtlas;
import imgui.ImDrawList;
import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.ApiStatus;

/**
 * Each line is painted on its own, at the resolution it is shown in, and kept by {@link ImGuiTextCache} unless it is to
 * be redrawn every frame.
 */
@ApiStatus.Internal
public record ImGuiTextImpl(FormattedText text, int color, float alpha, float scale, float wrapWidth,
        float lineHeight, boolean shadow, boolean centering, boolean redrawing) implements ImGuiText {
    // Room around a line, in font pixels, for glyphs reaching past it: italics, tall fonts and icons
    private static final int OVERFLOW = 6;
    private static final int FONT_LINE_HEIGHT = 9;
    private static final int OPAQUE = 0xFF000000;

    public static ImGuiText of(FormattedText text) {
        return new ImGuiTextImpl(text, 0xFFFFFF, 1.0F, 1.0F, Float.POSITIVE_INFINITY, FONT_LINE_HEIGHT, false, false,
                false);
    }

    @Override
    public ImGuiText withShadow() {
        return new ImGuiTextImpl(text, color, alpha, scale, wrapWidth, lineHeight, true, centering, redrawing);
    }

    @Override
    public ImGuiText withColor(int rgb) {
        return new ImGuiTextImpl(text, rgb & Tints.WHITE, alpha, scale, wrapWidth, lineHeight, shadow, centering,
                redrawing);
    }

    @Override
    public ImGuiText withAlpha(float alpha) {
        Checks.requireOpacity(alpha);

        return new ImGuiTextImpl(text, color, alpha, scale, wrapWidth, lineHeight, shadow, centering, redrawing);
    }

    @Override
    public ImGuiText withScale(float scale) {
        Checks.requirePositive(scale, "Text scale");

        return new ImGuiTextImpl(text, color, alpha, scale, wrapWidth, lineHeight, shadow, centering, redrawing);
    }

    @Override
    public ImGuiText wrapped(float width) {
        Checks.requirePositive(width, "Wrapping width");

        return new ImGuiTextImpl(text, color, alpha, scale, width, lineHeight, shadow, centering, redrawing);
    }

    @Override
    public ImGuiText centered() {
        return new ImGuiTextImpl(text, color, alpha, scale, wrapWidth, lineHeight, shadow, true, redrawing);
    }

    @Override
    public ImGuiText withLineHeight(float guiUnits) {
        Checks.requirePositive(guiUnits, "Line height");

        return new ImGuiTextImpl(text, color, alpha, scale, wrapWidth, guiUnits, shadow, centering, redrawing);
    }

    @Override
    public ImGuiText redrawnEveryFrame() {
        return new ImGuiTextImpl(text, color, alpha, scale, wrapWidth, lineHeight, shadow, centering, true);
    }

    @Override
    public int lineCount() {
        ImGuiBackend.requireFrame();

        return lines().size();
    }

    @Override
    public float width() {
        ImGuiBackend.requireFrame();

        return widest(lines()) * unit();
    }

    @Override
    public float height() {
        return lineCount() * lineHeight * unit();
    }

    @Override
    public void submit() {
        ImGuiBackend.requireFrame();

        List<FormattedCharSequence> lines = lines();
        int widest = widest(lines);
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        ImGui.dummy(widest * unit(), lines.size() * lineHeight * unit());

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
        float unit = unit();
        float framebufferScale = GuiScales.framebufferScale();
        float pixelsPerFontPixel = unit * framebufferScale;
        int tint = Tints.opacity(alpha);

        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            int lineWidth = font.width(line);

            if (lineWidth == 0) continue;

            int width = (int) Math.ceil((lineWidth + OVERFLOW * 2) * pixelsPerFontPixel);
            int height = (int) Math.ceil((FONT_LINE_HEIGHT + OVERFLOW * 2) * pixelsPerFontPixel);
            ImGuiRenderAtlas.Painter painter = canvas -> paint(canvas, line, pixelsPerFontPixel);
            Optional<ImGuiTexture> slot = redrawing
                    ? ImGuiRenderAtlas.queue(width, height, painter)
                    : ImGuiTextCache.request(line, new ImGuiTextCache.Look(color, shadow, pixelsPerFontPixel), width,
                            height, painter);

            if (slot.isEmpty()) continue;

            float offset = centering ? (widest - lineWidth) / 2.0F : 0.0F;
            // Starting on a whole pixel keeps pixel fonts sharp
            float left = Math.round((x + (offset - OVERFLOW) * unit) * framebufferScale) / framebufferScale;
            float top = Math.round((y + (i * lineHeight - OVERFLOW) * unit) * framebufferScale) / framebufferScale;
            slot.get().draw(drawList, left, top, width / framebufferScale, height / framebufferScale, tint);
        }
    }

    // The length of one font pixel in ImGui coordinates
    private float unit() {
        return GuiScales.guiPixel() * scale;
    }

    private List<FormattedCharSequence> lines() {
        int limit = Float.isInfinite(wrapWidth) ? Integer.MAX_VALUE : Math.max(1, (int) (wrapWidth / unit()));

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
    /*private void paint(ImGuiRenderAtlas.Canvas canvas, FormattedCharSequence line, float pixelsPerFontPixel) {
        canvas.pose().translate(canvas.x() + OVERFLOW * pixelsPerFontPixel, canvas.y() + OVERFLOW * pixelsPerFontPixel,
                0.0F);
        canvas.pose().scale(pixelsPerFontPixel, pixelsPerFontPixel, pixelsPerFontPixel);
        canvas.features().getSubmitNodeStorage().submitText(canvas.pose(), 0.0F, 0.0F, line, shadow,
                Font.DisplayMode.NORMAL, ImGuiRenderAtlas.FULL_BRIGHT, OPAQUE | color, 0, 0);
    }
    *///?} else {
    private void paint(ImGuiRenderAtlas.Canvas canvas, FormattedCharSequence line, float pixelsPerFontPixel) {
        canvas.graphics().pose().translate(canvas.x() + OVERFLOW * pixelsPerFontPixel,
                canvas.y() + OVERFLOW * pixelsPerFontPixel, 0.0F);
        canvas.graphics().pose().scale(pixelsPerFontPixel, pixelsPerFontPixel, 1.0F);
        canvas.graphics().drawString(Minecraft.getInstance().font, line, 0, 0, OPAQUE | color, shadow);
    }
    //?}
}
