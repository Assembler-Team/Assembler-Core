package com.macuguita.assembler_core.testmod.editor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * The text of an editor with its cursor, selection and history, without anything of how it is shown.
 *
 * <p>Every change keeps the state before it as a step of the history, except that characters typed or deleted one
 * after another, with little time between them, share one step.
 */
final class TextDocument {
    private static final int MAX_STEPS = 100;
    private static final long MERGE_NANOS = 1_000_000_000L;
    private static final int SECTION_SIGN = 0xA7;
    private static final int DELETE = 0x7F;

    private enum Change {
        TYPING,
        DELETING,
        OTHER
    }

    private record State(String text, int anchor, int cursor) {}

    private final Deque<State> undoSteps = new ArrayDeque<>();
    private final Deque<State> redoSteps = new ArrayDeque<>();
    private String text = "";
    private int anchor;
    private int cursor;
    private int limit = Integer.MAX_VALUE;
    // Counts the changes to the text
    private int version;
    private Change lastChange = Change.OTHER;
    private long lastChangeTime;
    // Where the cursor was left by the last change; a change elsewhere starts a new step
    private int lastChangeCursor = -1;

    String text() {
        return text;
    }

    int anchor() {
        return anchor;
    }

    int cursor() {
        return cursor;
    }

    int start() {
        return Math.min(anchor, cursor);
    }

    int end() {
        return Math.max(anchor, cursor);
    }

    boolean hasSelection() {
        return anchor != cursor;
    }

    String selectedText() {
        return text.substring(start(), end());
    }

    int version() {
        return version;
    }

    int limit() {
        return limit;
    }

    void reset(String replacement) {
        text = fitted(clean(replacement), limit);
        anchor = text.length();
        cursor = anchor;
        undoSteps.clear();
        redoSteps.clear();
        lastChangeCursor = -1;
        version++;
    }

    void setLimit(int newLimit) {
        if (newLimit < 0) {
            throw new IllegalArgumentException("A character limit cannot be " + newLimit);
        }

        limit = newLimit;

        if (text.length() <= limit) return;

        String cut = fitted(text, limit);
        apply(cut, Math.min(anchor, cut.length()), Math.min(cursor, cut.length()), Change.OTHER);
    }

    void select(int newAnchor, int newCursor) {
        Objects.checkIndex(newAnchor, text.length() + 1);
        Objects.checkIndex(newCursor, text.length() + 1);

        anchor = boundary(newAnchor);
        cursor = boundary(newCursor);
    }

    void moveTo(int position, Selecting selecting) {
        cursor = boundary(Math.max(0, Math.min(position, text.length())));

        if (selecting == Selecting.DROP) anchor = cursor;
    }

    enum Selecting {
        DROP,
        EXTEND
    }

    boolean replace(int start, int end, String replacement) {
        Objects.checkFromToIndex(start, end, text.length());

        int from = boundary(start);
        int to = boundary(end);
        String written = clean(replacement);

        if ((long) text.length() - (to - from) + written.length() > limit) return false;

        splice(from, to, written, Change.OTHER);

        return true;
    }

    // Over the selection; what does not fit within the limit is left out
    void insert(String inserted) {
        String cleaned = clean(inserted);
        String written = fitted(cleaned, Math.max(0, limit - (text.length() - (end() - start()))));

        if (written.isEmpty() && (!cleaned.isEmpty() || !hasSelection())) return;

        boolean typed = !hasSelection() && written.codePointCount(0, written.length()) == 1 && !written.equals("\n");
        splice(start(), end(), written, typed ? Change.TYPING : Change.OTHER);
    }

    // The selection, or everything between the cursor and the given position
    void delete(int towards) {
        if (hasSelection()) {
            splice(start(), end(), "", Change.OTHER);
            return;
        }

        int other = boundary(Math.max(0, Math.min(towards, text.length())));

        if (other == cursor) return;

        boolean single = text.codePointCount(Math.min(other, cursor), Math.max(other, cursor)) == 1;
        splice(Math.min(other, cursor), Math.max(other, cursor), "", single ? Change.DELETING : Change.OTHER);
    }

    boolean undo() {
        return step(undoSteps, redoSteps);
    }

    boolean redo() {
        return step(redoSteps, undoSteps);
    }

    boolean canUndo() {
        return !undoSteps.isEmpty();
    }

    boolean canRedo() {
        return !redoSteps.isEmpty();
    }

    int before(int position) {
        return position <= 0 ? 0 : text.offsetByCodePoints(position, -1);
    }

    int after(int position) {
        return position >= text.length() ? text.length() : text.offsetByCodePoints(position, 1);
    }

    int wordStartBefore(int position) {
        int at = position;

        while (at > 0 && !isWordCharacter(text.codePointBefore(at))) at = before(at);
        while (at > 0 && isWordCharacter(text.codePointBefore(at))) at = before(at);

        return at;
    }

    int wordEndAfter(int position) {
        int at = position;

        while (at < text.length() && !isWordCharacter(text.codePointAt(at))) at = after(at);
        while (at < text.length() && isWordCharacter(text.codePointAt(at))) at = after(at);

        return at;
    }

    boolean selectWordAt(int position) {
        int start = position;
        int end = position;

        while (start > 0 && isWordCharacter(text.codePointBefore(start))) start = before(start);
        while (end < text.length() && isWordCharacter(text.codePointAt(end))) end = after(end);

        if (start == end) return false;

        anchor = start;
        cursor = end;

        return true;
    }

    void selectParagraphAt(int position) {
        int start = text.lastIndexOf('\n', position - 1) + 1;
        int end = text.indexOf('\n', position);

        anchor = start;
        cursor = end < 0 ? text.length() : end;
    }

    private static boolean isWordCharacter(int codePoint) {
        return Character.isLetterOrDigit(codePoint) || codePoint == '_' || codePoint == '\'';
    }

    private void splice(int start, int end, String written, Change change) {
        String result = text.substring(0, start) + written + text.substring(end);
        int after = start + written.length();

        if (result.equals(text)) {
            anchor = after;
            cursor = after;
            return;
        }

        apply(result, after, after, change);
    }

    private void apply(String result, int newAnchor, int newCursor, Change change) {
        long now = System.nanoTime();
        boolean merged = change != Change.OTHER && change == lastChange && cursor == lastChangeCursor
                && now - lastChangeTime < MERGE_NANOS;

        if (!merged) push(undoSteps, new State(text, anchor, cursor));

        redoSteps.clear();
        text = result;
        anchor = newAnchor;
        cursor = newCursor;
        lastChange = change;
        lastChangeTime = now;
        lastChangeCursor = newCursor;
        version++;
    }

    private boolean step(Deque<State> from, Deque<State> to) {
        if (from.isEmpty()) return false;

        State state = from.pop();
        push(to, new State(text, anchor, cursor));
        text = fitted(state.text(), limit);
        anchor = Math.min(state.anchor(), text.length());
        cursor = Math.min(state.cursor(), text.length());
        lastChangeCursor = -1;
        version++;

        return true;
    }

    private static void push(Deque<State> steps, State state) {
        steps.push(state);

        if (steps.size() > MAX_STEPS) steps.removeLast();
    }

    // Never between the two halves of a surrogate pair
    private int boundary(int position) {
        boolean split = position > 0 && position < text.length() && Character.isLowSurrogate(text.charAt(position))
                && Character.isHighSurrogate(text.charAt(position - 1));

        return split ? position - 1 : position;
    }

    private static String fitted(String value, int length) {
        if (value.length() <= length) return value;

        boolean split = length > 0 && Character.isHighSurrogate(value.charAt(length - 1));

        return value.substring(0, split ? length - 1 : length);
    }

    private static String clean(String value) {
        Objects.requireNonNull(value, "text");

        return value.replace("\r\n", "\n")
                .replace('\r', '\n')
                .codePoints()
                .filter(TextDocument::isAllowed)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    private static boolean isAllowed(int codePoint) {
        return codePoint == '\n' || codePoint >= ' ' && codePoint != DELETE && codePoint != SECTION_SIGN;
    }
}
