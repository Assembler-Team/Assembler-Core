package com.macuguita.assembler_core.testmod.editor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Where every character of a styled text goes when it is wrapped to a width, and what each line looks like. All lengths
 * are in font pixels.
 *
 * <pre>
 * 1. ask the highlighter for the style of every character
 * 2. fill lines with characters until the next one does not fit
 * 3. break after the last space of the line, or before that character if the line has none
 * </pre>
 */
final class TextLayout {
    private final String text;
    private final Style[] styles;
    // The distance of every character from the left edge of its line
    private final float[] offsets;
    private final List<Line> lines = new ArrayList<>();

    // From start to before end, which leaves out a line break
    record Line(int start, int end, float width, Component content, Ending ending) {}

    enum Ending {
        WRAPPED,
        BROKEN
    }

    private TextLayout(String text) {
        this.text = text;
        this.styles = new Style[text.length()];
        this.offsets = new float[text.length()];
    }

    static TextLayout of(String text, TextEditor.@Nullable Highlighter highlighter, float width) {
        TextLayout layout = new TextLayout(text);
        Arrays.fill(layout.styles, Style.EMPTY);

        if (highlighter != null) highlighter.highlight(text, layout::style);

        layout.wrap(width);

        return layout;
    }

    private void style(int start, int end, Style style) {
        Objects.checkFromToIndex(start, end, text.length());
        Objects.requireNonNull(style, "style");

        for (int i = start; i < end; i++) {
            styles[i] = style.applyTo(styles[i]);
        }
    }

    private void wrap(float width) {
        StringSplitter splitter = Minecraft.getInstance().font.getSplitter();
        int lineStart = 0;
        // The position after the last space of the line being filled
        int breakAt = -1;
        float x = 0.0F;
        int at = 0;

        while (at < text.length()) {
            int codePoint = text.codePointAt(at);
            int next = at + Character.charCount(codePoint);

            if (codePoint == '\n') {
                addLine(lineStart, at, x, Ending.BROKEN);
                lineStart = next;
                breakAt = -1;
                x = 0.0F;
                at = next;
                continue;
            }

            float advance = splitter.stringWidth(FormattedCharSequence.codepoint(codePoint, styles[at]));

            // Spaces may reach past the edge, so that no line starts with the space between two words
            if (x + advance > width && codePoint != ' ' && at > lineStart) {
                int end = breakAt > lineStart ? breakAt : at;
                float endX = end == at ? x : offsets[end];
                addLine(lineStart, end, endX, Ending.WRAPPED);

                for (int i = end; i < at; i++) {
                    offsets[i] -= endX;
                }

                x -= endX;
                lineStart = end;
                breakAt = -1;
                continue;
            }

            offsets[at] = x;

            if (next - at > 1) offsets[at + 1] = x;

            x += advance;
            at = next;

            if (codePoint == ' ') breakAt = at;
        }

        addLine(lineStart, text.length(), x, Ending.BROKEN);
    }

    private void addLine(int start, int end, float width, Ending ending) {
        MutableComponent content = Component.empty();
        int from = start;

        for (int i = start + 1; i <= end; i++) {
            if (i == end || !styles[i].equals(styles[from])) {
                content.append(Component.literal(text.substring(from, i)).withStyle(styles[from]));
                from = i;
            }
        }

        lines.add(new Line(start, end, width, content, ending));
    }

    List<Line> lines() {
        return lines;
    }

    // The line the cursor is shown on when it is at this position
    int lineOf(int position) {
        for (int i = lines.size() - 1; i > 0; i--) {
            if (lines.get(i).start() <= position) return i;
        }

        return 0;
    }

    float offsetOf(int line, int position) {
        Line found = lines.get(line);

        return position >= found.end() ? found.width() : offsets[position];
    }

    // The last position the cursor can have on a line. On a wrapped line, its end is the start of the next one
    int lastPosition(int line) {
        Line found = lines.get(line);

        if (found.ending() == Ending.BROKEN || found.end() == found.start()) return found.end();

        return text.offsetByCodePoints(found.end(), -1);
    }

    // The position on a line closest to a distance from its left edge
    int positionAt(int line, float x) {
        int last = lastPosition(line);
        int at = lines.get(line).start();

        while (at < last) {
            int next = text.offsetByCodePoints(at, 1);

            if (x < (offsetOf(line, at) + offsetOf(line, next)) / 2.0F) return at;

            at = next;
        }

        return last;
    }
}
