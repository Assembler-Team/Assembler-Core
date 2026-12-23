package com.macuguita.assembler_core.client.api.widget;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.macuguita.assembler_core.api.text.RichText;
import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.anim.SmoothScroll;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.ImGuiIO;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiKey;
import com.macuguita.imgui.flag.ImGuiMouseButton;
import com.macuguita.imgui.flag.ImGuiMouseCursor;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * A text box written in Minecraft's font, as NPC Assembler draws its dialog text: the textured text field frame, the
 * text with Minecraft's text renderer, a blinking one pixel cursor, a blue selection, undo and redo. It wraps long lines
 * unless it is {@linkplain #setSingleLine(boolean) a single line}, which scrolls sideways to the cursor instead.
 * {@link ImGuiWidgets#textField} and {@link ImGuiWidgets#textArea} are drawn with it.
 *
 * <p>A box made for {@linkplain RichText rich text} colors the markup as it is typed and completes {@code ${...}}
 * variables from a list.
 *
 * <p>Keep one instance for each box, and submit it every frame with {@link #submit(String, float, float)}. Only one
 * text box has the keyboard at a time. Lengths named in pixels are Minecraft GUI units.
 */
public final class ImGuiTextBox {
    /**
     * The colors of a box, as {@code 0xRRGGBB}.
     *
     * @param text the text
     * @param markup the markup characters of rich text
     * @param variable the {@code ${...}} variables of rich text
     * @param translation the {@code $<...>} translations of rich text
     * @param cursor the cursor
     * @param placeholder the text shown while the box is empty
     */
    public record Palette(int text, int markup, int variable, int translation, int cursor, int placeholder) {
        /** NPC Assembler's dialog text: white, with gray markup, blue variables and green translations. */
        public static final Palette DIALOG = new Palette(0xFFFFFF, 0x6E6E6E, 0x9CF0FF, 0xB8F28C, 0xD0D0D0, 0xA0A0A0);
        /** All white, with a gray placeholder. */
        public static final Palette PLAIN = new Palette(0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xD0D0D0, 0xA0A0A0);
    }

    /**
     * Gives the styled text of a part of a line, for syntax highlighting.
     */
    @FunctionalInterface
    public interface Styler {
        /**
         * Styles the characters from {@code begin} to {@code end} of the whole text.
         *
         * @param text the whole text
         * @param begin the first character of the part
         * @param end the character after the part
         * @return the part, styled; its characters must be exactly those of the part
         */
        FormattedText style(String text, int begin, int end);
    }

    private static final ResourceLocation TEXT_FIELD = Skin.sprite("text_field");
    private static final ResourceLocation TEXT_FIELD_FOCUSED = Skin.sprite("text_field_focused");
    private static final float LINE_HEIGHT = 9.0F;
    private static final float INSET = 4.0F;
    // How far below the middle of a one line box its text is, like the frames of assembler_core's fields
    private static final float SINGLE_LINE_DROP = 2.0F;
    private static final int SELECTION = 0x902A6CE0;
    private static final int DEFAULT_TEXT = 0xFFFFFF;
    private static final int DEFAULT_HINT = 0xA0A0A0;
    private static final float COMPLETION_ROW_HEIGHT = 12.0F;
    private static final int COMPLETION_BACKGROUND = 0xD8000000;
    private static final int COMPLETION_SELECTED = 0xFFFF00;
    private static final int COMPLETION_TEXT = 0xAAAAAA;
    private static final int MAX_UNDO = 100;
    private static final long UNDO_MERGE_MS = 1000L;
    private static final long BLINK_MS = 350L;

    private static WeakReference<ImGuiTextBox> activeFocus = new WeakReference<>(null);

    private record LineRange(int start, int end) {}

    private final boolean richText;
    private final @Nullable Palette palette;
    private final List<String> variableNames;
    private final SmoothScroll scroll = SmoothScroll.create();
    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();

    private String text = "";
    private int cursor;
    private int selectAnchor;
    private int characterLimit = Integer.MAX_VALUE;
    private Component placeholder = Component.empty();
    private boolean readOnly;
    private boolean frameless;
    private boolean singleLine;
    private boolean enterPressed;
    private float hScroll;
    private int textColor = -1;
    private @Nullable Styler styler;
    private boolean dragging;
    private boolean focusRequested;
    private boolean cursorPlaced;
    private long focusTime = millis();
    private long lastEditTime;
    private boolean newUndoStep = true;
    private boolean scrollToCursor;

    private @Nullable String parsedFor;
    private List<RichText.Token> tokens = List.of();
    private List<String> suggestions = List.of();
    private int suggestionStart;
    private int selectedSuggestion;
    private @Nullable String laidOutFor;
    private float laidOutWidth = -1.0F;
    private List<LineRange> lines = List.of(new LineRange(0, 0));

    /**
     * Creates an empty plain text box of several lines, in the theme's text field colors.
     */
    public ImGuiTextBox() {
        this(false, null, List.of());
    }

    /**
     * Creates an empty text box of several lines.
     *
     * @param richText whether the text is {@link RichText} markup, colored as it is typed
     * @param palette the colors of the box, or null for the theme's text field colors (with {@link Palette#DIALOG}'s
     * markup colors)
     * @param variableNames the variables {@code ${} completes, empty for none
     */
    public ImGuiTextBox(boolean richText, @Nullable Palette palette, List<String> variableNames) {
        this.richText = richText;
        this.palette = palette;
        this.variableNames = List.copyOf(variableNames);
    }

    /**
     * @return the text being edited
     */
    public String text() {
        return text;
    }

    /**
     * Replaces the text, puts the cursor at its end and forgets the undo history.
     *
     * @param value the new text
     */
    public void setText(String value) {
        Objects.requireNonNull(value, "value");
        setTextInternal(value.length() > characterLimit ? value.substring(0, characterLimit) : value,
                value.length(), false);
        undoStack.clear();
        redoStack.clear();
        newUndoStep = true;
    }

    /**
     * @param limit the most characters the text can have, at least 1
     */
    public void setCharacterLimit(int limit) {
        this.characterLimit = Math.max(1, limit);
    }

    /**
     * @param placeholder what is shown while the text is empty and the box does not have the keyboard
     */
    public void setPlaceholder(Component placeholder) {
        this.placeholder = Objects.requireNonNull(placeholder, "placeholder");
    }

    /**
     * @param frameless whether the box is drawn without its text field frame, on a background of its own
     */
    public void setFrameless(boolean frameless) {
        this.frameless = frameless;
    }

    /**
     * @param singleLine whether the box is one line that scrolls sideways; Enter then does not add a line, see
     * {@link #consumeEnter()}
     */
    public void setSingleLine(boolean singleLine) {
        this.singleLine = singleLine;
        this.laidOutFor = null;
    }

    /**
     * @param rgb the color of the text as {@code 0xRRGGBB}, or -1 for the theme's text field color
     */
    public void setTextColor(int rgb) {
        this.textColor = rgb < 0 ? -1 : rgb & 0xFFFFFF;
    }

    /**
     * @param styler what styles the text, or null for plain text
     */
    public void setStyler(@Nullable Styler styler) {
        this.styler = styler;
    }

    /**
     * @param readOnly whether the text can be selected and copied but not changed
     */
    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;

        if (readOnly && isFocused()) {
            activeFocus.clear();
            dragging = false;
        }
    }

    /**
     * Whether Enter was pressed in a single line box since the last call.
     *
     * @return whether it was
     */
    public boolean consumeEnter() {
        boolean pressed = enterPressed;
        enterPressed = false;

        return pressed;
    }

    /**
     * @return whether any text box has the keyboard
     */
    public static boolean anyFocused() {
        return activeFocus.get() != null;
    }

    /**
     * Takes the keyboard away from the text box that has it.
     */
    public static void clearFocus() {
        activeFocus.clear();
    }

    /**
     * Gives this box the keyboard.
     */
    public void focus() {
        focusRequested = true;
        activeFocus = new WeakReference<>(this);
        focusTime = millis();
    }

    /**
     * @return whether this box has the keyboard
     */
    public boolean isFocused() {
        return activeFocus.get() == this;
    }

    /**
     * @return whether the user has put the cursor somewhere, by clicking or typing
     */
    public boolean isCursorPlaced() {
        return cursorPlaced;
    }

    /**
     * @return the cursor, as an index in the text
     */
    public int cursor() {
        return cursor;
    }

    /**
     * @return the start of the selection, the cursor if nothing is selected
     */
    public int selectionStart() {
        return Math.min(cursor, selectAnchor);
    }

    /**
     * @return the end of the selection, the cursor if nothing is selected
     */
    public int selectionEnd() {
        return Math.max(cursor, selectAnchor);
    }

    /**
     * @return whether some text is selected
     */
    public boolean hasSelection() {
        return cursor != selectAnchor;
    }

    /**
     * Selects from {@code start} to {@code end}, the cursor going to the end.
     *
     * @param start the first selected character
     * @param end the character after the selection
     */
    public void select(int start, int end) {
        selectAnchor = clampIndex(start);
        cursor = clampIndex(end);
        cursorPlaced = true;
    }

    /**
     * Selects the word at the cursor: the characters around it that are neither spaces nor {@code separators}.
     *
     * @param separators the characters that end a word, besides spaces
     * @return whether there was a word there
     */
    public boolean selectWordAtCursor(String separators) {
        Objects.requireNonNull(separators, "separators");
        int length = text.length();
        int at = cursor < length && !Character.isWhitespace(text.charAt(cursor)) ? cursor
                : cursor > 0 && !Character.isWhitespace(text.charAt(cursor - 1)) ? cursor - 1 : -1;

        if (at < 0) return false;

        int start = at;
        while (start > 0 && isWordChar(text.charAt(start - 1), separators)) start--;
        int end = at + 1;
        while (end < length && isWordChar(text.charAt(end), separators)) end++;

        if (start == end) return false;

        selectAnchor = start;
        cursor = end;

        return true;
    }

    private static long millis() {
        return System.nanoTime() / 1_000_000L;
    }

    /**
     * Selects the word at the cursor: in rich text, the markup characters end a word too.
     *
     * @return whether there was a word there
     */
    public boolean selectWordAtCursor() {
        return selectWordAtCursor(richText ? RichText.SPECIAL : "");
    }

    /**
     * Selects everything around the cursor up to the spaces, markup included.
     *
     * @return whether there was something there
     */
    public boolean selectStyledWordAtCursor() {
        return selectWordAtCursor("");
    }

    private static boolean isWordChar(char c, String separators) {
        return !Character.isWhitespace(c) && separators.indexOf(c) < 0;
    }

    /**
     * @return whether there is something to undo
     */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * @return whether there is something to redo
     */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /**
     * Undoes the last change.
     *
     * @return whether there was one
     */
    public boolean undo() {
        return stepHistory(undoStack, redoStack);
    }

    /**
     * Redoes the last undone change.
     *
     * @return whether there was one
     */
    public boolean redo() {
        return stepHistory(redoStack, undoStack);
    }

    /**
     * Replaces the selection, or inserts at the cursor, as one step of the undo history.
     *
     * @param insertion what to put in its place
     */
    public void replaceSelection(String insertion) {
        Objects.requireNonNull(insertion, "insertion");
        replaceSelection(insertion, true);
    }

    /**
     * Puts {@code prefix} and {@code suffix} around the selection, or takes them away if they already are around it.
     *
     * @param prefix what goes before
     * @param suffix what goes after
     */
    public void toggleWrap(String prefix, String suffix) {
        int from = selectionStart();
        int to = selectionEnd();

        if (from == to) return;

        String selected = text.substring(from, to);
        boolean wrappedOutside = from >= prefix.length() && to + suffix.length() <= text.length()
                && text.startsWith(prefix, from - prefix.length()) && text.startsWith(suffix, to);

        if (wrappedOutside) {
            String next = text.substring(0, from - prefix.length()) + selected + text.substring(to + suffix.length());
            recordChange(next, from - prefix.length() + selected.length(), true);
            selectAnchor = from - prefix.length();
            cursor = selectAnchor + selected.length();
            return;
        }

        boolean wrappedInside = selected.length() > prefix.length() + suffix.length()
                && selected.startsWith(prefix) && selected.endsWith(suffix);

        if (wrappedInside) {
            String inner = selected.substring(prefix.length(), selected.length() - suffix.length());
            recordChange(text.substring(0, from) + inner + text.substring(to), from + inner.length(), true);
            selectAnchor = from;
            cursor = from + inner.length();
            return;
        }

        recordChange(text.substring(0, from) + prefix + selected + suffix + text.substring(to),
                from + prefix.length() + selected.length(), true);
        selectAnchor = from + prefix.length();
        cursor = selectAnchor + selected.length();
    }

    /**
     * Puts the selection in {@code [...](color)}, the {@link RichText} markup of colored text.
     *
     * @param colorSpec the color, such as {@code #ff8800} or {@code gold}
     */
    public void applyColor(String colorSpec) {
        int from = selectionStart();
        int to = selectionEnd();

        if (from == to) return;

        String selected = text.substring(from, to);
        String inserted = "[" + selected + "](" + colorSpec + ")";
        recordChange(text.substring(0, from) + inserted + text.substring(to), from + inserted.length(), true);
        selectAnchor = from + 1;
        cursor = from + 1 + selected.length();
    }

    /**
     * Takes the {@link RichText} markup out of the selection.
     */
    public void clearStyles() {
        int from = selectionStart();
        int to = selectionEnd();

        if (from == to) return;

        String cleaned = RichText.removeStyles(text.substring(from, to));
        recordChange(text.substring(0, from) + cleaned + text.substring(to), from + cleaned.length(), true);
        selectAnchor = from;
        cursor = from + cleaned.length();
    }

    /**
     * Puts {@code open} and {@code close} around the selection, or around {@code fallback} at the cursor, and selects
     * what is between them.
     *
     * @param open what goes before
     * @param close what goes after
     * @param fallback what goes between them when nothing is selected
     */
    public void insertReplacement(String open, String close, String fallback) {
        int from = selectionStart();
        int to = selectionEnd();
        String body = from < to ? text.substring(from, to) : fallback;
        String inserted = open + body + close;
        recordChange(text.substring(0, from) + inserted + text.substring(to), from + open.length() + body.length(),
                true);
        selectAnchor = from + open.length();
        cursor = selectAnchor + body.length();
        cursorPlaced = true;
    }

    /**
     * Submits the box at the cursor and returns whether its text changed during this frame.
     *
     * @param id the ImGui identifier of the box, unique in its window
     * @param width the width in ImGui coordinates
     * @param height the height in ImGui coordinates
     * @return whether the text changed
     */
    @Contract(mutates = "this")
    public boolean submit(String id, float width, float height) {
        Objects.requireNonNull(id, "id");
        String before = text;
        float unit = ImGuiScaling.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        boolean focused = !readOnly && isFocused();

        if (!frameless && width > 0.0F && height > 0.0F) {
            ImGuiSprite.of(ThemeLook.sprite(focused ? TEXT_FIELD_FOCUSED : TEXT_FIELD))
                    .draw(ImGui.getWindowDrawList(), x, y, width, height);
        }

        float pad = INSET * unit;
        float innerW = Math.max(20.0F, (width - pad * 2.0F) / unit);
        ensureLayout(innerW);

        if (focused) {
            ImGui.getIO().setWantTextInput(true);
            handleKeyboard();
            ensureLayout(innerW);
            updateSuggestions();
        } else {
            suggestions = List.of();
        }

        // The child is inset in the frame: a click on the frame's padding still places the cursor
        boolean overPadding = ImGui.isWindowHovered() && ImGui.isMouseHoveringRect(x, y, x + width, y + height);
        float viewW = Math.max(1.0F, width - pad * 2.0F);
        // A single line sits on whole pixels, a little below the middle of the frame
        float spare = height / unit - LINE_HEIGHT;
        float drop = frameless ? 0.0F : SINGLE_LINE_DROP;
        float padY = singleLine ? Math.max(0.0F, Math.min((float) Math.floor(spare / 2.0F) + drop, spare)) * unit : pad;
        float viewH = Math.max(1.0F, singleLine ? LINE_HEIGHT * unit : height - padY * 2.0F);
        float startX = ImGui.getCursorPosX();
        float startY = ImGui.getCursorPosY();

        if (singleLine) keepCursorInView(viewW / unit);

        ImGui.setCursorPos(startX + pad, startY + padY);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);

        if (ImGuiWidgets.beginChild("##text_box_" + id, viewW, viewH, ImGuiWindowFlags.NoScrollWithMouse)) {
            scroll.apply();
            float contentX = ImGui.getCursorScreenPosX();
            float contentY = ImGui.getCursorScreenPosY();
            float contentH = Math.max(viewH, lines.size() * LINE_HEIGHT * unit);
            ImGui.invisibleButton("##hit_" + id, viewW, contentH);
            boolean hovered = ImGui.isItemHovered() || overPadding;

            if (hovered && !readOnly) ImGui.setMouseCursor(ImGuiMouseCursor.TextInput);

            handleMouse(hovered, contentX, contentY, unit);

            if (scrollToCursor) {
                followCursor(viewH, unit);
            }

            drawContents(ImGui.getWindowDrawList(), contentX - hScroll * unit, contentY, viewW, unit, isFocused());

            if (isFocused() && !suggestions.isEmpty()) {
                int cursorLine = lineOf(cursor);
                LineRange range = lines.get(cursorLine);
                float cursorX = contentX - hScroll * unit
                        + Minecraft.getInstance().font.width(text.substring(range.start(), cursor)) * unit;
                float popupY = contentY + (cursorLine + 1) * LINE_HEIGHT * unit + unit;
                drawSuggestions(ImGui.getForegroundDrawList(), cursorX, popupY, unit);
            }
        }

        ImGuiWidgets.endChild();
        ImGui.popStyleColor();
        // What follows goes below the whole frame
        ImGui.setCursorPos(startX, startY);
        ImGui.dummy(width, height);
        focusRequested = false;

        return !text.equals(before);
    }

    private void keepCursorInView(float viewGui) {
        Font font = Minecraft.getInstance().font;
        float cursorGui = font.width(text.substring(0, Math.min(cursor, text.length())));

        if (font.width(text) + 2.0F <= viewGui) {
            hScroll = 0.0F;
        } else if (cursorGui - hScroll > viewGui - 2.0F) {
            hScroll = cursorGui - viewGui + 2.0F;
        } else if (cursorGui < hScroll) {
            hScroll = cursorGui;
        }

        hScroll = Math.max(0.0F, hScroll);
    }

    private void handleMouse(boolean hovered, float contentX, float contentY, float unit) {
        if (ImGui.isMouseClicked(ImGuiMouseButton.Left)) {
            if (hovered && !readOnly) {
                activeFocus = new WeakReference<>(this);
                focusTime = millis();
                cursorPlaced = true;
                int clicked = indexAt(ImGui.getMousePosX() - contentX + hScroll * unit,
                        ImGui.getMousePosY() - contentY, unit);
                cursor = clicked;

                if (!ImGui.getIO().getKeyShift()) selectAnchor = clicked;

                dragging = true;
            } else if (isFocused() && !focusRequested) {
                activeFocus.clear();
                dragging = false;
            }
        }

        if (dragging) {
            if (ImGui.isMouseDown(ImGuiMouseButton.Left)) {
                cursor = indexAt(ImGui.getMousePosX() - contentX + hScroll * unit, ImGui.getMousePosY() - contentY,
                        unit);
                focusTime = millis();
            } else {
                dragging = false;
            }
        }
    }

    private void followCursor(float viewH, float unit) {
        float lineTop = lineOf(cursor) * LINE_HEIGHT * unit;
        float lineBottom = lineTop + LINE_HEIGHT * unit;
        float current = ImGui.getScrollY();

        if (lineTop < current) {
            scroll.jumpTo(lineTop);
            ImGui.setScrollY(lineTop);
        } else if (lineBottom > current + viewH) {
            float next = Math.max(0.0F, lineBottom - viewH);
            scroll.jumpTo(next);
            ImGui.setScrollY(next);
        }

        scrollToCursor = false;
    }

    private int baseTextColor() {
        if (textColor >= 0) return textColor;

        if (palette != null) return palette.text();

        return ThemeLook.inks(TEXT_FIELD).map(ThemeLook.Inks::first).orElse(DEFAULT_TEXT);
    }

    private int hintColor() {
        if (palette != null) return palette.placeholder();

        return ThemeLook.inks(TEXT_FIELD).map(ThemeLook.Inks::second).orElse(DEFAULT_HINT);
    }

    private int cursorColor() {
        return palette != null ? palette.cursor() : baseTextColor();
    }

    private Palette markupColors() {
        return palette != null ? palette : Palette.DIALOG;
    }

    private void drawContents(ImDrawList drawList, float left, float top, float contentW, float unit,
            boolean focused) {
        Font font = Minecraft.getInstance().font;

        if (text.isEmpty() && !focused && !placeholder.getString().isEmpty()) {
            ImGuiText.of(placeholder).withColor(hintColor()).wrapped(contentW).draw(drawList, left, top);
            return;
        }

        int color = baseTextColor();
        List<RichText.Token> lineTokens = richText && styler == null ? tokens() : List.of();
        int selA = selectionStart();
        int selB = selectionEnd();
        boolean blink = focused && ((millis() - focusTime) / BLINK_MS) % 2L == 0L;

        for (int i = 0; i < lines.size(); i++) {
            LineRange line = lines.get(i);
            float y = top + i * LINE_HEIGHT * unit;

            if (selA < selB && selB > line.start() && selA <= line.end()) {
                int from = Math.max(selA, line.start());
                int to = Math.min(selB, line.end());
                float sx1 = left + font.width(text.substring(line.start(), from)) * unit;
                float sx2 = selB > line.end()
                        ? left + font.width(text.substring(line.start(), line.end())) * unit + 4.0F * unit
                        : left + font.width(text.substring(line.start(), to)) * unit;
                drawList.addRectFilled(sx1, y, sx2, y + LINE_HEIGHT * unit, Tints.of(SELECTION & 0xFFFFFF,
                        (SELECTION >>> 24) / 255.0F));
            }

            if (line.end() > line.start()) {
                FormattedText styled = styler != null ? styler.style(text, line.start(), line.end())
                        : richText ? styledLine(lineTokens, line.start(), line.end())
                        : FormattedText.of(text.substring(line.start(), line.end()));
                ImGuiText.of(styled).withColor(color).draw(drawList, left, y);
            }

            if (blink && cursor >= line.start() && cursor <= line.end()) {
                float cx = left + font.width(text.substring(line.start(), cursor)) * unit;
                // From a pixel above the glyphs' tops to a pixel short of the line's bottom. The view clips at its
                // top, so a one line box lets the cursor reach that pixel above it, in the frame's inner edge
                float viewX = ImGui.getWindowPosX();
                float viewY = ImGui.getWindowPosY();
                float above = singleLine ? unit : 0.0F;
                drawList.pushClipRect(viewX, viewY - above, viewX + ImGui.getWindowWidth(),
                        viewY + ImGui.getWindowHeight(), false);
                drawList.addRectFilled(cx, y - unit, cx + unit, y + (LINE_HEIGHT - 1.0F) * unit,
                        Tints.of(cursorColor(), 1.0F));
                drawList.popClipRect();
            }
        }
    }

    private void handleKeyboard() {
        ImGuiIO io = ImGui.getIO();
        boolean ctrl = io.getKeyCtrl() || io.getKeySuper();
        boolean shift = io.getKeyShift();

        // The completion list first
        if (!suggestions.isEmpty()) {
            if (ImGui.isKeyPressed(ImGuiKey.UpArrow, true)) {
                selectedSuggestion = (selectedSuggestion + suggestions.size() - 1) % suggestions.size();
                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.DownArrow, true)) {
                selectedSuggestion = (selectedSuggestion + 1) % suggestions.size();
                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.Tab, false) || ImGui.isKeyPressed(ImGuiKey.Enter, false)
                    || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false)) {
                applySuggestion();
                return;
            }
        }

        if (ctrl && !io.getKeyAlt()) {
            if (ImGui.isKeyPressed(ImGuiKey.A, false)) {
                selectAnchor = 0;
                cursor = text.length();
                cursorPlaced = true;
                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.C, false) && hasSelection()) {
                ImGui.setClipboardText(text.substring(selectionStart(), selectionEnd()));
                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.X, false) && hasSelection()) {
                ImGui.setClipboardText(text.substring(selectionStart(), selectionEnd()));
                replaceSelection("", true);
                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.V, false)) {
                String clip = ImGui.getClipboardText();

                if (clip != null && !clip.isEmpty()) {
                    String pasted = clip.replace("\r\n", "\n").replace('\r', '\n');
                    replaceSelection(singleLine ? pasted.replace('\n', ' ') : pasted, true);
                }

                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.Z, false)) {
                if (shift) {
                    redo();
                } else {
                    undo();
                }

                return;
            }

            if (ImGui.isKeyPressed(ImGuiKey.Y, false)) {
                redo();
                return;
            }
        }

        if (ImGui.isKeyPressed(ImGuiKey.LeftArrow, true)) {
            moveCursor(ctrl ? wordLeft(cursor) : Math.max(0, cursor - 1), shift);
        } else if (ImGui.isKeyPressed(ImGuiKey.RightArrow, true)) {
            moveCursor(ctrl ? wordRight(cursor) : Math.min(text.length(), cursor + 1), shift);
        } else if (ImGui.isKeyPressed(ImGuiKey.UpArrow, true)) {
            moveVertical(-1, shift);
        } else if (ImGui.isKeyPressed(ImGuiKey.DownArrow, true)) {
            moveVertical(1, shift);
        } else if (ImGui.isKeyPressed(ImGuiKey.Home, false)) {
            moveCursor(lines.get(lineOf(cursor)).start(), shift);
        } else if (ImGui.isKeyPressed(ImGuiKey.End, false)) {
            moveCursor(lines.get(lineOf(cursor)).end(), shift);
        } else if (ImGui.isKeyPressed(ImGuiKey.Backspace, true)) {
            if (hasSelection()) {
                replaceSelection("", false);
            } else if (cursor > 0) {
                int target = ctrl ? wordLeft(cursor) : cursor - 1;
                recordChange(text.substring(0, target) + text.substring(cursor), target, false);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.Delete, true)) {
            if (hasSelection()) {
                replaceSelection("", false);
            } else if (cursor < text.length()) {
                int target = ctrl ? wordRight(cursor) : cursor + 1;
                recordChange(text.substring(0, cursor) + text.substring(target), cursor, false);
            }
        } else if (ImGui.isKeyPressed(ImGuiKey.Enter, true) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, true)) {
            if (singleLine) {
                enterPressed = true;
            } else {
                replaceSelection("\n", true);
            }
        }

        String typed = ImGuiScreen.typedText();

        if (!typed.isEmpty()) {
            StringBuilder clean = new StringBuilder(typed.length());

            for (int i = 0; i < typed.length(); i++) {
                char c = typed.charAt(i);

                if (c >= 32 && c != 127) clean.append(c);
            }

            if (!clean.isEmpty()) replaceSelection(clean.toString(), false);
        }
    }

    private boolean stepHistory(Deque<String> from, Deque<String> to) {
        if (from.isEmpty()) return false;

        String current = text;
        String next = from.pop();
        to.push(current);
        int sameEnd = 0;

        while (sameEnd < Math.min(next.length(), current.length())
                && next.charAt(next.length() - 1 - sameEnd) == current.charAt(current.length() - 1 - sameEnd)) {
            sameEnd++;
        }

        setTextInternal(next, next.length() - sameEnd, false);
        newUndoStep = true;
        focus();

        return true;
    }

    private void recordChange(String nextText, int nextCursor, boolean forceNewStep) {
        if (nextText.length() > characterLimit) nextText = nextText.substring(0, characterLimit);

        if (nextText.equals(text)) {
            cursor = clampIndex(nextCursor);
            selectAnchor = cursor;
            return;
        }

        long now = millis();

        if (forceNewStep || newUndoStep || now - lastEditTime > UNDO_MERGE_MS) {
            undoStack.push(text);

            while (undoStack.size() > MAX_UNDO) undoStack.removeLast();
        }

        redoStack.clear();
        lastEditTime = now;
        newUndoStep = forceNewStep;
        setTextInternal(nextText, nextCursor, false);
    }

    private void setTextInternal(String nextText, int nextCursor, boolean keepAnchor) {
        this.text = nextText;
        this.cursor = clampIndex(nextCursor);
        this.selectAnchor = keepAnchor ? clampIndex(selectAnchor) : cursor;
        this.scrollToCursor = true;
        this.focusTime = millis();
    }

    private int clampIndex(int index) {
        return Math.max(0, Math.min(text.length(), index));
    }

    private void replaceSelection(String insertion, boolean forceNewStep) {
        cursorPlaced = true;
        int from = selectionStart();
        int to = selectionEnd();
        String next = text.substring(0, from) + insertion + text.substring(to);
        recordChange(next, Math.min(characterLimit, from + insertion.length()), forceNewStep);
    }

    private void moveCursor(int next, boolean selecting) {
        cursor = clampIndex(next);

        if (!selecting) selectAnchor = cursor;

        cursorPlaced = true;
        scrollToCursor = true;
        focusTime = millis();
    }

    private void moveVertical(int delta, boolean selecting) {
        int line = lineOf(cursor);
        int nextLine = Math.max(0, Math.min(lines.size() - 1, line + delta));

        if (nextLine == line) return;

        Font font = Minecraft.getInstance().font;
        int xPx = font.width(text.substring(lines.get(line).start(), cursor));
        LineRange target = lines.get(nextLine);
        int offset = font.plainSubstrByWidth(text.substring(target.start(), target.end()), xPx).length();
        moveCursor(target.start() + offset, selecting);
    }

    private int wordLeft(int from) {
        int i = from;

        while (i > 0 && Character.isWhitespace(text.charAt(i - 1))) i--;
        while (i > 0 && !Character.isWhitespace(text.charAt(i - 1))) i--;

        return i;
    }

    private int wordRight(int from) {
        int i = from;

        while (i < text.length() && !Character.isWhitespace(text.charAt(i))) i++;
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) i++;

        return i;
    }

    private void drawSuggestions(ImDrawList drawList, float x, float y, float unit) {
        Font font = Minecraft.getInstance().font;
        float widest = 0.0F;

        for (String name : suggestions) widest = Math.max(widest, font.width(name) * unit);

        drawList.addRectFilled(x, y, x + widest + 6.0F * unit, y + suggestions.size() * COMPLETION_ROW_HEIGHT * unit,
                Tints.of(COMPLETION_BACKGROUND & 0xFFFFFF, (COMPLETION_BACKGROUND >>> 24) / 255.0F));

        for (int i = 0; i < suggestions.size(); i++) {
            ImGuiText.of(Component.literal(suggestions.get(i)))
                    .withColor(i == selectedSuggestion ? COMPLETION_SELECTED : COMPLETION_TEXT)
                    .withShadow()
                    .draw(drawList, x + 3.0F * unit, y + (i * COMPLETION_ROW_HEIGHT + 2.0F) * unit);
        }
    }

    // Lists the variables that complete what is typed after an unescaped "${"
    private void updateSuggestions() {
        if (variableNames.isEmpty()) {
            suggestions = List.of();
            return;
        }

        int start = cursor;

        while (start > 0 && isNameChar(text.charAt(start - 1))) start--;

        if (start < 2 || text.charAt(start - 1) != '{' || text.charAt(start - 2) != '$') {
            suggestions = List.of();
            return;
        }

        int backslashes = 0;

        for (int i = start - 3; i >= 0 && text.charAt(i) == '\\'; i--) backslashes++;

        if (backslashes % 2 != 0) {
            suggestions = List.of();
            return;
        }

        String typed = text.substring(start, cursor).toLowerCase(Locale.ROOT);
        boolean closed = cursor < text.length() && text.charAt(cursor) == '}';
        List<String> found = new ArrayList<>();

        for (String name : variableNames) {
            String lower = name.toLowerCase(Locale.ROOT);

            if (lower.startsWith(typed) && !(closed && lower.equals(typed))) found.add(name);
        }

        if (!found.equals(suggestions)) {
            suggestions = found;
            selectedSuggestion = 0;
        }

        suggestionStart = start;
    }

    private void applySuggestion() {
        String name = suggestions.get(selectedSuggestion);
        int end = cursor;

        while (end < text.length() && isNameChar(text.charAt(end))) end++;

        if (end < text.length() && text.charAt(end) == '}') end++;

        String inserted = name + "}";
        recordChange(text.substring(0, suggestionStart) + inserted + text.substring(end),
                suggestionStart + inserted.length(), true);
        suggestions = List.of();
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private List<RichText.Token> tokens() {
        if (!text.equals(parsedFor)) {
            parsedFor = text;
            tokens = RichText.tokens(text);
        }

        return tokens;
    }

    private FormattedText styledLine(List<RichText.Token> lineTokens, int begin, int end) {
        Palette colors = markupColors();
        List<FormattedText> parts = new ArrayList<>();
        Style markup = Style.EMPTY.withColor(TextColor.fromRgb(colors.markup()));

        for (RichText.Token token : lineTokens) {
            int from = Math.max(token.start(), begin);
            int to = Math.min(token.end(), end);

            if (from >= to) continue;

            String piece = text.substring(from, to);

            switch (token.kind()) {
                case MARKUP -> parts.add(FormattedText.of(piece, markup));
                case VARIABLE -> parts.add(FormattedText.of(piece,
                        token.style().withColor(TextColor.fromRgb(colors.variable()))));
                case TRANSLATION -> parts.add(FormattedText.of(piece,
                        token.style().withColor(TextColor.fromRgb(colors.translation()))));
                case TEXT -> {
                    boolean escape = token.end() - token.start() == 2 && text.charAt(token.start()) == '\\'
                            && token.content().length() == 1;

                    if (escape && from == token.start()) {
                        parts.add(FormattedText.of("\\", markup));
                        piece = piece.substring(1);
                    }

                    if (!piece.isEmpty()) parts.add(FormattedText.of(piece, token.style()));
                }
            }
        }

        return FormattedText.composite(parts);
    }

    private void ensureLayout(float widthGuiUnits) {
        if (text.equals(laidOutFor) && Math.abs(widthGuiUnits - laidOutWidth) < 0.5F) return;

        laidOutFor = text;
        laidOutWidth = widthGuiUnits;
        List<LineRange> next = new ArrayList<>();

        if (singleLine) {
            next.add(new LineRange(0, text.length()));
        } else if (text.isEmpty()) {
            next.add(new LineRange(0, 0));
        } else {
            Minecraft.getInstance().font.getSplitter().splitLines(text, Math.max(10, (int) widthGuiUnits),
                    Style.EMPTY, false, (style, begin, end) -> next.add(new LineRange(begin, end)));

            if (text.charAt(text.length() - 1) == '\n') next.add(new LineRange(text.length(), text.length()));
        }

        lines = next.isEmpty() ? List.of(new LineRange(0, 0)) : next;
    }

    private int lineOf(int index) {
        for (int i = 0; i < lines.size(); i++) {
            LineRange line = lines.get(i);

            if (index >= line.start() && index <= line.end()) return i;
        }

        return Math.max(0, lines.size() - 1);
    }

    private int indexAt(float localX, float localY, float unit) {
        int lineIndex = Math.max(0, Math.min(lines.size() - 1, (int) (localY / (LINE_HEIGHT * unit))));
        LineRange line = lines.get(lineIndex);
        int guiX = Math.max(0, Math.round(localX / unit));
        String slice = text.substring(line.start(), line.end());

        return line.start() + Minecraft.getInstance().font.plainSubstrByWidth(slice, guiX).length();
    }
}
