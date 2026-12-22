package com.macuguita.assembler_core.impl.config.toml;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Writes a {@link TomlTable} as a document. The tables in it become {@code [sections]}, lists of tables inline arrays.
 */
public final class TomlWriter {
    private static final Pattern BARE_KEY = Pattern.compile("[A-Za-z0-9_-]+");
    private static final int LINE_LENGTH = 100;

    private TomlWriter() {}

    public static String write(TomlTable table) {
        StringBuilder out = new StringBuilder();
        writeTable(out, table, "");

        return out.toString();
    }

    /** A value as it is written on one line, such as after the {@code =} of a key. */
    public static String writeValue(Object value) {
        StringBuilder out = new StringBuilder();
        writeValue(out, value);

        return out.toString();
    }

    private static void writeTable(StringBuilder out, TomlTable table, String path) {
        // Keys of the table itself have to come before the headers of the tables in it
        for (Map.Entry<String, Object> entry : table.values().entrySet()) {
            if (entry.getValue() instanceof TomlTable) continue;

            writeComment(out, table.commentOf(entry.getKey()));
            out.append(key(entry.getKey())).append(" = ");
            writeEntryValue(out, entry.getValue());
            out.append('\n');
        }

        for (Map.Entry<String, Object> entry : table.values().entrySet()) {
            if (!(entry.getValue() instanceof TomlTable child)) continue;

            String childPath = path.isEmpty() ? key(entry.getKey()) : path + "." + key(entry.getKey());

            if (!out.isEmpty()) out.append('\n');

            writeComment(out, table.commentOf(entry.getKey()));
            out.append('[').append(childPath).append("]\n");
            writeTable(out, child, childPath);
        }
    }

    private static void writeComment(StringBuilder out, String comment) {
        if (comment.isEmpty()) return;

        for (String line : comment.split("\r?\n", -1)) {
            out.append('#');

            if (!line.isEmpty()) out.append(' ');

            // Control characters are not allowed in comments
            line.chars().filter(c -> c == '\t' || c >= 0x20 && c != 0x7F).forEach(c -> out.append((char) c));
            out.append('\n');
        }
    }

    // Long arrays are written over several lines, which inline tables may not be
    private static void writeEntryValue(StringBuilder out, Object value) {
        int start = out.length();
        writeValue(out, value);

        if (!(value instanceof List<?> list) || list.isEmpty() || out.length() - start <= LINE_LENGTH) return;

        out.setLength(start);
        out.append("[\n");

        for (Object element : list) {
            out.append("    ");
            writeValue(out, element);
            out.append(",\n");
        }

        out.append(']');
    }

    private static void writeValue(StringBuilder out, Object value) {
        if (value instanceof String string) {
            writeString(out, string);
        } else if (value instanceof Double number) {
            out.append(number(number));
        } else if (value instanceof List<?> list) {
            List<String> elements = new ArrayList<>(list.size());

            for (Object element : list) {
                StringBuilder written = new StringBuilder();
                writeValue(written, element);
                elements.add(written.toString());
            }

            out.append('[').append(String.join(", ", elements)).append(']');
        } else if (value instanceof TomlTable table) {
            List<String> entries = new ArrayList<>();

            for (Map.Entry<String, Object> entry : table.values().entrySet()) {
                StringBuilder written = new StringBuilder(key(entry.getKey())).append(" = ");
                writeValue(written, entry.getValue());
                entries.add(written.toString());
            }

            out.append('{').append(String.join(", ", entries)).append('}');
        } else {
            // Longs, booleans and the java.time types print as TOML writes them, apart from omitted seconds
            out.append(Temporals.format(value));
        }
    }

    private static String number(double number) {
        if (Double.isNaN(number)) return "nan";
        if (Double.isInfinite(number)) return number > 0 ? "inf" : "-inf";

        return Double.toString(number);
    }

    private static String key(String key) {
        if (BARE_KEY.matcher(key).matches()) return key;

        StringBuilder out = new StringBuilder();
        writeString(out, key);

        return out.toString();
    }

    private static void writeString(StringBuilder out, String string) {
        out.append('"');

        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);

            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\t' -> out.append("\\t");
                case '\n' -> out.append("\\n");
                case '\f' -> out.append("\\f");
                case '\r' -> out.append("\\r");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        out.append(String.format("\\u%04X", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }

        out.append('"');
    }
}
