package com.macuguita.assembler_core.testmod.editor;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGuiIO;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiKey;
import com.macuguita.imgui.flag.ImGuiMouseButton;
import com.macuguita.imgui.flag.ImGuiMouseCursor;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.internal.ImGui;
import com.macuguita.imgui.internal.flag.ImGuiItemFlags;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

import static com.macuguita.assembler_core.testmod.editor.TextDocument.Selecting;

/**
 * A wrapping, highlighting text editor built on nothing but Assembler Core's public API and Dear ImGui, as an example
 * of making a widget of your own: {@link ImGuiText} measures and draws Minecraft text,
 * {@link ImGuiScreen#typedText()} reads what is typed, and Dear ImGui does the rest.
 *
 * <p>Every frame:
 * <pre>
 * 1. if focused, apply what was typed and the keys pressed
 * 2. lay the text out again if it or the width changed
 * 3. submit one item covering all of the text, and apply what the mouse did on it
 * 4. scroll to the cursor if it moved, then draw selection, text, cursor and completions
 * </pre>
 *
 * <p>Lengths named in pixels are Minecraft GUI units. It lays text out left to right, and does not notice fonts changed
 * by a resource reload until the text changes or {@link #refreshHighlighting} is called.
 */
public final class TextEditor {
    public enum Frame {
        THEME,
        TEXTURED,
        NONE
    }

    @FunctionalInterface
    public interface Highlighter {
        void highlight(String text, Styles styles);
    }

    @FunctionalInterface
    public interface Styles {
        void apply(int start, int end, Style style);
    }

    @FunctionalInterface
    public interface Completer {
        List<Completion> complete(String text, int cursor);
    }

    // Replaces the text from start to before end
    public record Completion(Component label, int start, int end, String replacement) {}

    private static final float LINE_HEIGHT = 9.0F;
    private static final float INSET = 4.0F;
    private static final float BROKEN_SELECTION_WIDTH = 4.0F;
    private static final float COMPLETION_HEIGHT = 12.0F;
    private static final float COMPLETION_INSET = 2.0F;
    private static final long BLINK_NANOS = 500_000_000L;
    private static final int TEXTURED_TEXT = 0xFFFFFF;
    private static final int COMPLETION_BACKGROUND = 0xD0000000;
    private static final int CHOSEN_COMPLETION = 0xFFFF00;
    private static final int OTHER_COMPLETION = 0xAAAAAA;

    private static final int WHITE = 0xFFFFFF;
    private static final ImGuiSprite TEXT_FIELD = sprite("text_field");
    private static final ImGuiSprite TEXT_FIELD_FOCUSED = sprite("text_field_focused");

    private static WeakReference<@Nullable TextEditor> focused = new WeakReference<>(null);

    private final TextDocument document = new TextDocument();
    private final Map<Character, Runnable> shortcuts = new HashMap<>();
    private Component placeholder = Component.empty();
    private Frame frame = Frame.THEME;
    @Nullable
    private Integer textColor;
    @Nullable
    private Highlighter highlighter;
    @Nullable
    private Completer completer;

    @Nullable
    private TextLayout layout;
    private int layoutVersion;
    private float layoutWidth;
    // The width of the text in font pixels, known once submitted
    private float wrapWidth = Float.MAX_VALUE;

    private List<Completion> completions = List.of();
    private int completionVersion = -1;
    private int completionCursor = -1;
    private int chosenCompletion;

    private int reportedVersion;
    private int submittedFrame;
    private boolean focusRequested;
    private boolean disabled;
    private boolean dragging;
    private long blinkStart;
    // Where the cursor was when the view last followed it
    private int followedCursor = -1;
    private int followedVersion = -1;
    // The horizontal place Up and Down aim for, kept while they are used
    private float aimedX;
    private int aimedCursor = -1;
    private int pageLines = 1;
    private float cursorScreenX;
    private float cursorScreenY;

    public String text() {
        return document.text();
    }

    public void setText(String text) {
        document.reset(text);
        reportedVersion = document.version();
    }

    public int cursor() {
        return document.cursor();
    }

    public int selectionStart() {
        return document.start();
    }

    public int selectionEnd() {
        return document.end();
    }

    public boolean hasSelection() {
        return document.hasSelection();
    }

    public String selectedText() {
        return document.selectedText();
    }

    public void select(int anchor, int cursor) {
        document.select(anchor, cursor);
    }

    public boolean selectWord() {
        return document.selectWordAt(document.cursor());
    }

    public boolean replace(int start, int end, String replacement) {
        return document.replace(start, end, replacement);
    }

    public boolean toggleWrap(String open, String close) {
        Objects.requireNonNull(open, "open");
        Objects.requireNonNull(close, "close");

        String text = document.text();
        int start = document.start();
        int end = document.end();
        String inner = document.selectedText();

        if (inner.length() >= open.length() + close.length() && inner.startsWith(open) && inner.endsWith(close)) {
            return wrapped(start, end, inner.substring(open.length(), inner.length() - close.length()));
        }

        if (start >= open.length() && text.startsWith(open, start - open.length()) && text.startsWith(close, end)) {
            return wrapped(start - open.length(), end + close.length(), inner);
        }

        return wrapped(start, end, open + inner + close, open.length(), inner.length());
    }

    private boolean wrapped(int start, int end, String replacement) {
        return wrapped(start, end, replacement, 0, replacement.length());
    }

    private boolean wrapped(int start, int end, String replacement, int skipped, int selected) {
        if (!document.replace(start, end, replacement)) return false;

        document.select(start + skipped, start + skipped + selected);

        return true;
    }

    public boolean undo() {
        return document.undo();
    }

    public boolean redo() {
        return document.redo();
    }

    public boolean canUndo() {
        return document.canUndo();
    }

    public boolean canRedo() {
        return document.canRedo();
    }

    public int characterLimit() {
        return document.limit();
    }

    public void setCharacterLimit(int limit) {
        document.setLimit(limit);
    }

    public void setPlaceholder(Component placeholder) {
        this.placeholder = Objects.requireNonNull(placeholder, "placeholder");
    }

    public void setFrame(Frame frame) {
        this.frame = Objects.requireNonNull(frame, "frame");
    }

    public void setTextColor(int rgb) {
        textColor = rgb & WHITE;
    }

    public void setHighlighter(Highlighter highlighter) {
        this.highlighter = Objects.requireNonNull(highlighter, "highlighter");
        refreshHighlighting();
    }

    public void refreshHighlighting() {
        layout = null;
    }

    public void setCompleter(Completer completer) {
        this.completer = Objects.requireNonNull(completer, "completer");
        completionVersion = -1;
    }

    public void setShortcut(char letter, Runnable action) {
        Objects.requireNonNull(action, "action");

        if (letter < 'a' || letter > 'z') {
            throw new IllegalArgumentException("A shortcut needs a letter from a to z, not " + letter);
        }

        shortcuts.put(letter, action);
    }

    public void focus() {
        focusRequested = true;
    }

    public boolean isFocused() {
        return focused.get() == this;
    }

    private static void clearFocus() {
        focused = new WeakReference<>(null);
    }

    private void claimFocus() {
        focused = new WeakReference<>(this);
    }

    public float cursorScreenX() {
        return cursorScreenX;
    }

    public float cursorScreenY() {
        return cursorScreenY;
    }

    private static ImGuiSprite sprite(String name) {
        return ImGuiSprite.of(ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, name));
    }

    private static boolean isMac() {
        return ImGui.getIO().getConfigMacOSXBehaviors();
    }

    public boolean submit(String id, float width, float height) {
        Objects.requireNonNull(id, "id");

        // An editor that was not submitted in the last frame has lost the keyboard
        if (isFocused() && (disabled || ImGui.getFrameCount() - submittedFrame > 1)) clearFocus();

        submittedFrame = ImGui.getFrameCount();

        if (isFocused()) applyInputs();

        float pixel = ImGuiScaling.guiPixel();
        wrapWidth = Math.max(1.0F, (width - ImGui.getStyle().getScrollbarSize()) / pixel - 2.0F * INSET);
        pushFrame(width, height);

        if (ImGui.beginChild(id, width, height, false, ImGuiWindowFlags.NoMove)) {
            submitContents(pixel);
        }

        ImGui.endChild();
        popFrame();

        if (isFocused()) {
            ImGuiIO io = ImGui.getIO();
            io.setWantTextInput(true);
            io.setWantCaptureKeyboard(true);
        }

        boolean changed = reportedVersion != document.version();
        reportedVersion = document.version();

        return changed;
    }

    private void pushFrame(float width, float height) {
        if (frame == Frame.TEXTURED && ImGui.isRectVisible(width, height)) {
            ImGuiSprite sprite = isFocused() ? TEXT_FIELD_FOCUSED : TEXT_FIELD;
            sprite.draw(ImGui.getWindowDrawList(), ImGui.getCursorScreenPosX(), ImGui.getCursorScreenPosY(), width,
                    height);
        }

        ImGui.pushStyleColor(ImGuiCol.ChildBg, frame == Frame.THEME ? ImGui.getColorU32(ImGuiCol.FrameBg) : 0);
        ImGui.pushStyleColor(ImGuiCol.ScrollbarBg, frame == Frame.THEME ? ImGui.getColorU32(ImGuiCol.ScrollbarBg) : 0);
        ImGui.pushStyleVar(ImGuiStyleVar.ChildRounding, ImGui.getStyle().getFrameRounding());
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0.0F, 0.0F);
    }

    private void popFrame() {
        ImGui.popStyleVar(2);
        ImGui.popStyleColor(2);
    }

    private void submitContents(float pixel) {
        float inset = INSET * pixel;
        float lineHeight = LINE_HEIGHT * pixel;
        float viewHeight = ImGui.getWindowHeight();
        float left = ImGui.getCursorScreenPosX() + inset;
        float top = ImGui.getCursorScreenPosY() + inset;
        float contentHeight = layout().lines().size() * lineHeight + 2.0F * inset;
        pageLines = Math.max(1, (int) ((viewHeight - 2.0F * inset) / lineHeight));

        ImGui.invisibleButton("##text", Math.max(1.0F, ImGui.getContentRegionAvailX()),
                Math.max(contentHeight, viewHeight));
        disabled = (ImGui.getItemFlags() & ImGuiItemFlags.Disabled) != 0;

        if (!disabled) applyMouse(left, top, pixel);

        follow(pixel, viewHeight);

        TextLayout current = layout();
        int cursorLine = current.lineOf(document.cursor());
        cursorScreenX = left + current.offsetOf(cursorLine, document.cursor()) * pixel;
        cursorScreenY = top + cursorLine * lineHeight;

        ImDrawList drawList = ImGui.getWindowDrawList();
        int color = textColor != null ? textColor : frame == Frame.TEXTURED ? TEXTURED_TEXT : themeTextColor();
        float viewTop = ImGui.getWindowPosY();
        drawSelection(drawList, current, left, top, pixel);
        drawText(drawList, current, left, top, pixel, color, viewTop, viewTop + viewHeight);

        if (!isFocused()) return;

        if ((System.nanoTime() - blinkStart) / BLINK_NANOS % 2L == 0L) {
            drawList.addRectFilled(cursorScreenX, cursorScreenY - pixel, cursorScreenX + pixel,
                    cursorScreenY + lineHeight, opaque(color));
        }

        if (cursorScreenY >= viewTop - lineHeight && cursorScreenY < viewTop + viewHeight) drawCompletions(pixel);
    }

    // Between Minecraft's 0xRRGGBB and the packed colors of Dear ImGui, which have red and blue the other way round
    private static int opaque(int rgb) {
        return 0xFF000000 | swapRedAndBlue(rgb);
    }

    private static int themeTextColor() {
        return swapRedAndBlue(ImGui.getColorU32(ImGuiCol.Text));
    }

    private static int swapRedAndBlue(int color) {
        return (color & 0xFF) << 16 | (color & 0xFF00) | (color >> 16 & 0xFF);
    }

    private TextLayout layout() {
        if (layout == null || layoutVersion != document.version() || layoutWidth != wrapWidth) {
            layout = TextLayout.of(document.text(), highlighter, wrapWidth);
            layoutVersion = document.version();
            layoutWidth = wrapWidth;
        }

        return layout;
    }

    private void applyMouse(float left, float top, float pixel) {
        if (ImGui.isItemHovered()) ImGui.setMouseCursor(ImGuiMouseCursor.TextInput);

        ImGuiIO io = ImGui.getIO();

        if (ImGui.isItemActivated()) {
            claimFocus();
            blinkStart = System.nanoTime();
            int position = positionUnder(io, left, top, pixel);
            int clicks = ImGui.getMouseClickedCount(ImGuiMouseButton.Left);
            dragging = clicks < 2;

            if (clicks == 2) {
                if (!document.selectWordAt(position)) document.moveTo(position, Selecting.DROP);
            } else if (clicks >= 3) {
                document.selectParagraphAt(position);
            } else {
                document.moveTo(position, io.getKeyShift() ? Selecting.EXTEND : Selecting.DROP);
            }
        } else if (ImGui.isItemActive() && dragging) {
            document.moveTo(positionUnder(io, left, top, pixel), Selecting.EXTEND);
        } else if (isFocused() && !ImGui.isWindowHovered()
                && (ImGui.isMouseClicked(ImGuiMouseButton.Left) || ImGui.isMouseClicked(ImGuiMouseButton.Right))) {
            clearFocus();
        }

        // After the click that may have taken it away, as a button asking for it is clicked outside the editor
        if (focusRequested) {
            claimFocus();
            focusRequested = false;
            blinkStart = System.nanoTime();
            followedCursor = -1;
        }
    }

    private int positionUnder(ImGuiIO io, float left, float top, float pixel) {
        TextLayout current = layout();
        int line = (int) Math.floor((io.getMousePosY() - top) / (LINE_HEIGHT * pixel));

        if (line < 0) return 0;
        if (line >= current.lines().size()) return document.text().length();

        return current.positionAt(line, (io.getMousePosX() - left) / pixel);
    }

    // Scrolls so that the cursor is in view, only after it moved, so that the text can be scrolled away from it
    private void follow(float pixel, float viewHeight) {
        if (followedCursor == document.cursor() && followedVersion == document.version()) return;

        followedCursor = document.cursor();
        followedVersion = document.version();
        blinkStart = System.nanoTime();

        float lineHeight = LINE_HEIGHT * pixel;
        float lineTop = layout().lineOf(document.cursor()) * lineHeight;
        float lineBottom = lineTop + lineHeight + 2.0F * INSET * pixel;

        if (lineTop < ImGui.getScrollY()) {
            ImGui.setScrollY(lineTop);
        } else if (lineBottom > ImGui.getScrollY() + viewHeight) {
            ImGui.setScrollY(lineBottom - viewHeight);
        }
    }

    private void drawSelection(ImDrawList drawList, TextLayout current, float left, float top, float pixel) {
        if (!document.hasSelection()) return;

        float lineHeight = LINE_HEIGHT * pixel;
        int color = ImGui.getColorU32(ImGuiCol.TextSelectedBg);

        for (int i = 0; i < current.lines().size(); i++) {
            TextLayout.Line line = current.lines().get(i);
            int from = Math.max(document.start(), line.start());
            int to = Math.min(document.end(), line.end());
            boolean pastBreak = line.ending() == TextLayout.Ending.BROKEN && document.start() <= line.end()
                    && document.end() > line.end();

            if (from >= to && !pastBreak) continue;

            float fromX = current.offsetOf(i, from);
            float toX = current.offsetOf(i, Math.max(from, to)) + (pastBreak ? BROKEN_SELECTION_WIDTH : 0.0F);
            drawList.addRectFilled(left + fromX * pixel, top + i * lineHeight, left + toX * pixel,
                    top + (i + 1) * lineHeight, color);
        }
    }

    private void drawText(ImDrawList drawList, TextLayout current, float left, float top, float pixel, int color,
            float viewTop, float viewBottom) {
        float lineHeight = LINE_HEIGHT * pixel;

        if (document.text().isEmpty()) {
            ImGuiText.of(placeholder)
                    .withColor(color)
                    .withAlpha(0.5F)
                    .wrapped(wrapWidth * pixel)
                    .draw(drawList, left, top);
            return;
        }

        int first = Math.max(0, (int) ((viewTop - top) / lineHeight));
        int end = Math.min(current.lines().size(), (int) ((viewBottom - top) / lineHeight) + 1);

        for (int i = first; i < end; i++) {
            ImGuiText.of(current.lines().get(i).content()).withColor(color).draw(drawList, left, top + i * lineHeight);
        }
    }

    private void drawCompletions(float pixel) {
        List<Completion> offered = completions();

        if (offered.isEmpty()) return;

        float rowHeight = COMPLETION_HEIGHT * pixel;
        float inset = COMPLETION_INSET * pixel;
        float widest = 0.0F;

        for (Completion completion : offered) {
            widest = Math.max(widest, ImGuiText.of(completion.label()).width());
        }

        float x = cursorScreenX;
        float y = cursorScreenY + (LINE_HEIGHT + 1.0F) * pixel;
        // Above everything, as it reaches past the editor
        ImDrawList drawList = ImGui.getForegroundDrawList();
        drawList.addRectFilled(x, y, x + widest + 2.0F * inset, y + offered.size() * rowHeight, COMPLETION_BACKGROUND);

        for (int i = 0; i < offered.size(); i++) {
            ImGuiText.of(offered.get(i).label())
                    .withShadow()
                    .withColor(i == chosenCompletion ? CHOSEN_COMPLETION : OTHER_COMPLETION)
                    .draw(drawList, x + inset, y + i * rowHeight + inset);
        }
    }

    private List<Completion> completions() {
        if (completer == null) return List.of();

        if (completionVersion != document.version() || completionCursor != document.cursor()) {
            completionVersion = document.version();
            completionCursor = document.cursor();
            List<Completion> offered = Objects.requireNonNull(
                    completer.complete(document.text(), document.cursor()), "completions");

            if (!offered.equals(completions)) chosenCompletion = 0;

            completions = offered;
        }

        return completions;
    }

    private void applyInputs() {
        ImGuiScreen.typedText().codePoints().forEach(typed -> document.insert(Character.toString(typed)));

        if (!applyToCompletions()) applyKeys();
    }

    private boolean applyToCompletions() {
        List<Completion> offered = completions();

        if (offered.isEmpty()) return false;

        if (ImGui.isKeyPressed(ImGuiKey.UpArrow)) {
            chosenCompletion = Math.floorMod(chosenCompletion - 1, offered.size());
        } else if (ImGui.isKeyPressed(ImGuiKey.DownArrow)) {
            chosenCompletion = Math.floorMod(chosenCompletion + 1, offered.size());
        } else if (ImGui.isKeyPressed(ImGuiKey.Tab) || isEnterPressed()) {
            take(offered.get(chosenCompletion));
        } else if (ImGui.isKeyPressed(ImGuiKey.Escape)) {
            // Dismissed until the text or the cursor changes
            completions = List.of();
        } else {
            return false;
        }

        return true;
    }

    private static boolean isEnterPressed() {
        return ImGui.isKeyPressed(ImGuiKey.Enter) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter);
    }

    private void take(Completion completion) {
        document.replace(completion.start(), completion.end(), completion.replacement());
    }

    private void applyKeys() {
        ImGuiIO io = ImGui.getIO();
        // Dear ImGui reports Command as Control on macOS
        boolean primary = io.getKeyCtrl();
        boolean words = isMac() ? io.getKeyAlt() : primary;
        boolean ends = isMac() && primary;
        Selecting selecting = io.getKeyShift() ? Selecting.EXTEND : Selecting.DROP;
        int cursor = document.cursor();

        if (ImGui.isKeyPressed(ImGuiKey.LeftArrow)) {
            if (ends) {
                moveToLineStart(selecting);
            } else if (words) {
                document.moveTo(document.wordStartBefore(cursor), selecting);
            } else if (selecting == Selecting.DROP && document.hasSelection()) {
                document.moveTo(document.start(), selecting);
            } else {
                document.moveTo(document.before(cursor), selecting);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.RightArrow)) {
            if (ends) {
                moveToLineEnd(selecting);
            } else if (words) {
                document.moveTo(document.wordEndAfter(cursor), selecting);
            } else if (selecting == Selecting.DROP && document.hasSelection()) {
                document.moveTo(document.end(), selecting);
            } else {
                document.moveTo(document.after(cursor), selecting);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.UpArrow)) {
            if (ends) {
                document.moveTo(0, selecting);
            } else {
                moveVertically(-1, selecting);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.DownArrow)) {
            if (ends) {
                document.moveTo(document.text().length(), selecting);
            } else {
                moveVertically(1, selecting);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.PageUp)) {
            moveVertically(-pageLines, selecting);
        } else if (ImGui.isKeyPressed(ImGuiKey.PageDown)) {
            moveVertically(pageLines, selecting);
        } else if (ImGui.isKeyPressed(ImGuiKey.Home)) {
            if (primary) {
                document.moveTo(0, selecting);
            } else {
                moveToLineStart(selecting);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.End)) {
            if (primary) {
                document.moveTo(document.text().length(), selecting);
            } else {
                moveToLineEnd(selecting);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.Backspace)) {
            document.delete(words ? document.wordStartBefore(cursor) : document.before(cursor));
        } else if (ImGui.isKeyPressed(ImGuiKey.Delete)) {
            document.delete(words ? document.wordEndAfter(cursor) : document.after(cursor));
        } else if (isEnterPressed()) {
            document.insert("\n");
        } else if (ImGui.isKeyPressed(ImGuiKey.Escape)) {
            clearFocus();
        } else if (primary && !io.getKeyAlt()) {
            // Control with Alt is how some layouts type characters
            applyShortcut(selecting);
        }
    }

    private void applyShortcut(Selecting shift) {
        for (var shortcut : shortcuts.entrySet()) {
            if (shift == Selecting.DROP && isLetterPressed(shortcut.getKey())) {
                shortcut.getValue().run();
                return;
            }
        }

        if (isLetterPressed('a')) {
            document.select(0, document.text().length());
        } else if (isLetterPressed('c')) {
            copy();
        } else if (isLetterPressed('x')) {
            copy();

            if (document.hasSelection()) document.delete(document.cursor());
        } else if (isLetterPressed('v')) {
            String clipboard = ImGui.getClipboardText();

            if (clipboard != null) document.insert(clipboard);
        } else if (isLetterPressed('z') && shift == Selecting.DROP) {
            document.undo();
        } else if (isLetterPressed('z') || isLetterPressed('y')) {
            document.redo();
        }
    }

    private static boolean isLetterPressed(char letter) {
        return ImGui.isKeyPressed(ImGuiKey.A + letter - 'a');
    }

    private void copy() {
        if (document.hasSelection()) ImGui.setClipboardText(document.selectedText());
    }

    private void moveToLineStart(Selecting selecting) {
        TextLayout current = layout();
        document.moveTo(current.lines().get(current.lineOf(document.cursor())).start(), selecting);
    }

    private void moveToLineEnd(Selecting selecting) {
        TextLayout current = layout();
        document.moveTo(current.lastPosition(current.lineOf(document.cursor())), selecting);
    }

    private void moveVertically(int distance, Selecting selecting) {
        TextLayout current = layout();
        int line = current.lineOf(document.cursor());
        int target = line + distance;

        if (aimedCursor != document.cursor()) aimedX = current.offsetOf(line, document.cursor());

        if (target < 0) {
            document.moveTo(0, selecting);
        } else if (target >= current.lines().size()) {
            document.moveTo(document.text().length(), selecting);
        } else {
            document.moveTo(current.positionAt(target, aimedX), selecting);
        }

        aimedCursor = document.cursor();
    }
}
