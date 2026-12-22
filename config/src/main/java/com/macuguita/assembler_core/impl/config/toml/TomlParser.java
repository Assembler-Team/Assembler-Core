package com.macuguita.assembler_core.impl.config.toml;

import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a TOML 1.0 document.
 */
public final class TomlParser {
    private static final int END = -1;
    private static final int MAX_DEPTH = 128;

    private static final Pattern DECIMAL = Pattern.compile("[+-]?(0|[1-9](_?[0-9])*)");
    private static final Pattern PREFIXED = Pattern.compile(
            "0x[0-9A-Fa-f](_?[0-9A-Fa-f])*|0o[0-7](_?[0-7])*|0b[01](_?[01])*");
    private static final Pattern FLOAT = Pattern.compile(
            "[+-]?(0|[1-9](_?[0-9])*)(\\.[0-9](_?[0-9])*)?([eE][+-]?[0-9](_?[0-9])*)?");
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern TIME = Pattern.compile("\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?");
    private static final Pattern DATE_TIME = Pattern.compile(
            "(\\d{4}-\\d{2}-\\d{2})[Tt ](\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)([Zz]|[+-]\\d{2}:\\d{2})?");
    private static final int NANO_DIGITS = 9;

    private final String text;
    private final Set<List<?>> tableArrays = Collections.newSetFromMap(new IdentityHashMap<>());
    private int position;
    private int line = 1;
    private int depth;

    private TomlParser(String text) {
        this.text = text;
    }

    public static TomlTable parse(String text) throws TomlException {
        Objects.requireNonNull(text, "text");

        return new TomlParser(text.startsWith("\uFEFF") ? text.substring(1) : text).document();
    }

    private TomlTable document() throws TomlException {
        TomlTable root = new TomlTable();
        TomlTable current = root;

        while (true) {
            skipBlankLines();

            if (peek() == END) return root;

            if (peek() == '[') {
                current = header(root);
            } else {
                keyValue(current);
            }

            endOfLine();
        }
    }

    private TomlTable header(TomlTable root) throws TomlException {
        position++;
        boolean array = consume('[');
        List<String> path = key();
        expect(']');

        if (array) expect(']');

        TomlTable table = root;

        for (int i = 0; i < path.size() - 1; i++) {
            table = descend(table, path.get(i));
        }

        String name = path.get(path.size() - 1);

        return array ? appendTable(table, name) : defineTable(table, name);
    }

    private TomlTable descend(TomlTable table, String name) throws TomlException {
        Object value = table.get(name);

        if (value == null) {
            TomlTable child = new TomlTable();
            table.put(name, child);

            return child;
        }

        if (value instanceof TomlTable child && child.origin != TomlTable.Origin.INLINE) return child;
        // A header under an array of tables belongs to its last table
        if (value instanceof List<?> list && tableArrays.contains(list)) return (TomlTable) list.get(list.size() - 1);

        throw error("'" + name + "' is not a table that can be extended");
    }

    private TomlTable defineTable(TomlTable table, String name) throws TomlException {
        Object value = table.get(name);

        if (value == null) {
            TomlTable child = new TomlTable();
            child.origin = TomlTable.Origin.HEADER;
            table.put(name, child);

            return child;
        }

        if (value instanceof TomlTable child && child.origin == TomlTable.Origin.IMPLICIT) {
            child.origin = TomlTable.Origin.HEADER;

            return child;
        }

        throw error("'" + name + "' is already defined");
    }

    @SuppressWarnings("unchecked")
    private TomlTable appendTable(TomlTable table, String name) throws TomlException {
        Object value = table.get(name);
        List<Object> list;

        if (value == null) {
            list = new ArrayList<>();
            tableArrays.add(list);
            table.put(name, list);
        } else if (value instanceof List<?> existing && tableArrays.contains(existing)) {
            list = (List<Object>) existing;
        } else {
            throw error("'" + name + "' is already defined, and not as an array of tables");
        }

        TomlTable child = new TomlTable();
        child.origin = TomlTable.Origin.HEADER;
        list.add(child);

        return child;
    }

    private void keyValue(TomlTable table) throws TomlException {
        List<String> path = key();
        expect('=');
        skipSpaces();
        TomlTable target = table;

        for (int i = 0; i < path.size() - 1; i++) {
            String name = path.get(i);
            Object value = target.get(name);

            if (value == null) {
                TomlTable child = new TomlTable();
                child.origin = TomlTable.Origin.DOTTED;
                target.put(name, child);
                target = child;
            } else if (value instanceof TomlTable child
                    && (child.origin == TomlTable.Origin.DOTTED || child.origin == TomlTable.Origin.IMPLICIT)) {
                child.origin = TomlTable.Origin.DOTTED;
                target = child;
            } else {
                throw error("'" + name + "' cannot be extended with a dotted key");
            }
        }

        String name = path.get(path.size() - 1);

        if (target.get(name) != null) throw error("'" + name + "' is already defined");

        target.put(name, value());
    }

    private List<String> key() throws TomlException {
        List<String> path = new ArrayList<>();

        do {
            skipSpaces();
            path.add(simpleKey());
            skipSpaces();
        } while (consume('.'));

        return path;
    }

    private String simpleKey() throws TomlException {
        if (peek() == '"' || peek() == '\'') {
            if (startsWith("\"\"\"") || startsWith("'''")) throw error("A key cannot be a multi-line string");

            return string();
        }

        int start = position;

        while (isBareKey(peek())) {
            position++;
        }

        if (start == position) throw error("Expected a key");

        return text.substring(start, position);
    }

    private static boolean isBareKey(int c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '-';
    }

    private Object value() throws TomlException {
        return switch (peek()) {
            case '"', '\'' -> string();
            case '[' -> array();
            case '{' -> inlineTable();
            default -> literal();
        };
    }

    private List<Object> array() throws TomlException {
        enter();
        position++;
        List<Object> list = new ArrayList<>();

        while (true) {
            skipBlankLines();

            if (consume(']')) break;

            list.add(value());
            skipBlankLines();

            if (consume(']')) break;

            expect(',');
        }

        depth--;

        return list;
    }

    private TomlTable inlineTable() throws TomlException {
        enter();
        position++;
        TomlTable table = new TomlTable();
        skipSpaces();

        if (!consume('}')) {
            do {
                keyValue(table);
                skipSpaces();
            } while (consume(','));

            expect('}');
        }

        seal(table);
        depth--;

        return table;
    }

    private static void seal(TomlTable table) {
        table.origin = TomlTable.Origin.INLINE;

        for (Object value : table.values().values()) {
            if (value instanceof TomlTable child) seal(child);
        }
    }

    private void enter() throws TomlException {
        if (++depth > MAX_DEPTH) throw error("Values are nested too deeply");
    }

    private String string() throws TomlException {
        char quote = text.charAt(position);
        boolean multiline = startsWith(String.valueOf(quote).repeat(3));
        position += multiline ? 3 : 1;

        // A newline right after the opening quotes is not part of the string
        if (multiline) consumeNewline();

        StringBuilder out = new StringBuilder();

        while (true) {
            int c = peek();

            if (c == END) throw error("The string is not closed");

            if (c == quote) {
                if (!multiline) {
                    position++;

                    return out.toString();
                }

                int quotes = 0;

                while (peek() == quote) {
                    position++;
                    quotes++;
                }

                // Up to two quotes may stand right before the closing three
                if (quotes > 5) throw error("Too many quotes in a multi-line string");

                if (quotes >= 3) {
                    return out.append(String.valueOf(quote).repeat(quotes - 3)).toString();
                }

                out.append(String.valueOf(quote).repeat(quotes));
            } else if (c == '\\' && quote == '"') {
                position++;
                escape(out, multiline);
            } else if (c == '\n' || c == '\r') {
                if (!multiline || !consumeNewline()) throw error("A line break is not allowed here");

                out.append('\n');
            } else {
                if (c < 0x20 && c != '\t' || c == 0x7F) throw error("Control characters have to be escaped");

                out.append((char) c);
                position++;
            }
        }
    }

    private void escape(StringBuilder out, boolean multiline) throws TomlException {
        int c = peek();

        // A backslash at the end of a line removes the line break and all whitespace after it
        if (multiline && (c == ' ' || c == '\t' || c == '\n' || c == '\r')) {
            skipSpaces();

            if (!consumeNewline()) throw error("Unknown escape sequence");

            do {
                skipSpaces();
            } while (consumeNewline());

            return;
        }

        position++;

        switch (c) {
            case 'b' -> out.append('\b');
            case 't' -> out.append('\t');
            case 'n' -> out.append('\n');
            case 'f' -> out.append('\f');
            case 'r' -> out.append('\r');
            case '"' -> out.append('"');
            case '\\' -> out.append('\\');
            case 'u' -> codePoint(out, 4);
            case 'U' -> codePoint(out, 8);
            default -> throw error("Unknown escape sequence");
        }
    }

    private void codePoint(StringBuilder out, int digits) throws TomlException {
        int codePoint = 0;

        for (int i = 0; i < digits; i++) {
            int digit = peek() == END ? -1 : Character.digit((char) peek(), 16);

            if (digit < 0) throw error("Expected " + digits + " hexadecimal digits");

            codePoint = codePoint * 16 + digit;
            position++;
        }

        if (!Character.isValidCodePoint(codePoint) || codePoint >= 0xD800 && codePoint <= 0xDFFF) {
            throw error("Not a Unicode scalar value");
        }

        out.appendCodePoint(codePoint);
    }

    // Booleans, numbers, dates and times
    private Object literal() throws TomlException {
        int start = position;

        while (isLiteral(peek())) {
            position++;
        }

        // The date and time of a date-time may be separated by a space
        if (DATE.matcher(text.substring(start, position)).matches() && peek() == ' '
                && position + 1 < text.length() && Character.isDigit(text.charAt(position + 1))) {
            do {
                position++;
            } while (isLiteral(peek()));
        }

        String literal = text.substring(start, position);

        return switch (literal) {
            case "true" -> true;
            case "false" -> false;
            case "inf", "+inf" -> Double.POSITIVE_INFINITY;
            case "-inf" -> Double.NEGATIVE_INFINITY;
            case "nan", "+nan", "-nan" -> Double.NaN;
            default -> numberOrTime(literal);
        };
    }

    private static boolean isLiteral(int c) {
        return isBareKey(c) || c == '+' || c == '.' || c == ':';
    }

    private Object numberOrTime(String literal) throws TomlException {
        if (DECIMAL.matcher(literal).matches()) return integer(literal.replace("_", ""), 10);

        if (PREFIXED.matcher(literal).matches()) {
            int radix = switch (literal.charAt(1)) {
                case 'x' -> 16;
                case 'o' -> 8;
                default -> 2;
            };

            return integer(literal.substring(2).replace("_", ""), radix);
        }

        if (FLOAT.matcher(literal).matches()) return Double.parseDouble(literal.replace("_", ""));

        try {
            if (DATE.matcher(literal).matches()) return LocalDate.parse(literal);
            if (TIME.matcher(literal).matches()) return time(literal);

            Matcher dateTime = DATE_TIME.matcher(literal);

            if (dateTime.matches()) {
                LocalDateTime local = LocalDateTime.of(LocalDate.parse(dateTime.group(1)), time(dateTime.group(2)));
                String offset = dateTime.group(3);

                if (offset == null) return local;

                return OffsetDateTime.of(local, ZoneOffset.of(offset.equals("z") ? "Z" : offset));
            }
        } catch (DateTimeException e) {
            throw error("Not a valid date or time: " + literal);
        }

        throw error(literal.isEmpty() ? "Expected a value" : "Not a valid value: " + literal);
    }

    // Digits past nanoseconds are cut off, as TOML asks
    private static LocalTime time(String literal) {
        int dot = literal.indexOf('.');

        if (dot >= 0 && literal.length() > dot + 1 + NANO_DIGITS) {
            return LocalTime.parse(literal.substring(0, dot + 1 + NANO_DIGITS));
        }

        return LocalTime.parse(literal);
    }

    private long integer(String digits, int radix) throws TomlException {
        BigInteger number = new BigInteger(digits, radix);

        if (number.bitLength() > 63) throw error("The number does not fit in 64 bits: " + digits);

        return number.longValue();
    }

    private void endOfLine() throws TomlException {
        skipSpaces();
        skipComment();

        if (peek() != END && !consumeNewline()) throw error("Expected the end of the line");
    }

    private void skipBlankLines() throws TomlException {
        do {
            skipSpaces();
            skipComment();
        } while (consumeNewline());
    }

    private void skipSpaces() {
        while (peek() == ' ' || peek() == '\t') {
            position++;
        }
    }

    private void skipComment() throws TomlException {
        if (peek() != '#') return;

        while (peek() != END && peek() != '\n' && !startsWith("\r\n")) {
            int c = peek();

            if (c < 0x20 && c != '\t' || c == 0x7F) throw error("Control characters are not allowed in comments");

            position++;
        }
    }

    private boolean consumeNewline() {
        if (startsWith("\r\n")) {
            position += 2;
        } else if (peek() == '\n') {
            position++;
        } else {
            return false;
        }

        line++;

        return true;
    }

    private int peek() {
        return position < text.length() ? text.charAt(position) : END;
    }

    private boolean startsWith(String prefix) {
        return text.startsWith(prefix, position);
    }

    private boolean consume(char c) {
        if (peek() != c) return false;

        position++;

        return true;
    }

    private void expect(char c) throws TomlException {
        if (!consume(c)) throw error("Expected '" + c + "'");
    }

    private TomlException error(String message) {
        return new TomlException(message, line);
    }
}
