package com.macuguita.assembler_core.impl.config.toml;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * A table of a TOML document, in the order of its keys. A value is a {@link String}, {@link Long}, {@link Double},
 * {@link Boolean}, {@code OffsetDateTime}, {@code LocalDateTime}, {@code LocalDate}, {@code LocalTime}, a
 * {@code List} of values, or another table.
 */
public final class TomlTable {
    /** How a table came to be, which decides what may still be added to it while parsing. */
    enum Origin {
        /** Only named as part of the path of a header. */
        IMPLICIT,
        /** Defined by a header. */
        HEADER,
        /** Created by a dotted key. */
        DOTTED,
        /** Written inline, and complete. */
        INLINE
    }

    private final Map<String, Object> values = new LinkedHashMap<>();
    private final Map<String, String> comments = new LinkedHashMap<>();
    Origin origin = Origin.IMPLICIT;

    public void put(String key, Object value) {
        values.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
    }

    /**
     * @param key the key to look up
     * @return the value of the key, or {@code null} if the table has none, as with {@link Map#get}
     */
    public @Nullable Object get(String key) {
        return values.get(key);
    }

    /**
     * Sets the comment written above a key, which may span several lines.
     */
    public void comment(String key, String comment) {
        comments.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(comment, "comment"));
    }

    String commentOf(String key) {
        return comments.getOrDefault(key, "");
    }

    public Map<String, Object> values() {
        return Collections.unmodifiableMap(values);
    }
}
