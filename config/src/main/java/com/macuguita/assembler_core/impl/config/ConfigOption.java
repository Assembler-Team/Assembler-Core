package com.macuguita.assembler_core.impl.config;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import com.macuguita.assembler_core.api.config.ConfigPicker;
import com.macuguita.assembler_core.api.config.ConfigRange;
import org.jspecify.annotations.Nullable;

/**
 * A single setting. Its values are {@link Boolean}, {@link Integer} (also for colors), {@link Long}, {@link Float},
 * {@link Double}, {@link String}, an enum constant, or for a list, a {@link List} of those.
 */
public final class ConfigOption implements ConfigNode {
    // The fields from the root instance to the setting, the last being its own
    private final List<Field> fields;
    private final String path;
    private final String key;
    private final String filePath;
    private final List<String> comment;
    private final ValueType type;
    private final boolean list;
    private final List<Enum<?>> constants;
    private final @Nullable ConfigRange range;
    private final ConfigPicker.@Nullable Type picker;
    private final boolean restartRequired;
    private final Object defaultValue;

    ConfigOption(List<Field> fields, String path, String key, String filePath, List<String> comment, ValueType type,
            boolean list, List<Enum<?>> constants, @Nullable ConfigRange range, ConfigPicker.@Nullable Type picker,
            boolean restartRequired, Object defaultValue) {
        this.fields = List.copyOf(fields);
        this.path = path;
        this.key = key;
        this.filePath = filePath;
        this.comment = comment;
        this.type = type;
        this.list = list;
        this.constants = constants;
        this.range = range;
        this.picker = picker;
        this.restartRequired = restartRequired;
        this.defaultValue = defaultValue;
    }

    @Override
    public String name() {
        return fields.get(fields.size() - 1).getName();
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String key() {
        return key;
    }

    @Override
    public String filePath() {
        return filePath;
    }

    @Override
    public List<String> comment() {
        return comment;
    }

    /** The type of the value, or of its elements if it is a list. */
    public ValueType type() {
        return type;
    }

    public boolean isList() {
        return list;
    }

    /** The values of an enum, empty for other types. */
    public List<Enum<?>> constants() {
        return constants;
    }

    public @Nullable ConfigRange range() {
        return range;
    }

    public ConfigPicker.@Nullable Type picker() {
        return picker;
    }

    public boolean restartRequired() {
        return restartRequired;
    }

    public Object defaultValue() {
        return copy(defaultValue);
    }

    /** The value in an instance of the config class. Lists are copies. */
    public Object read(Object root) {
        Object value = ConfigSchema.get(fields.get(fields.size() - 1), owner(root));

        if (value == null) return defaultValue();

        return copy(value);
    }

    public void write(Object root, Object value) {
        ConfigSchema.set(fields.get(fields.size() - 1), owner(root), copy(value));
    }

    private Object owner(Object root) {
        Object owner = root;

        for (int i = 0; i < fields.size() - 1; i++) {
            Object next = ConfigSchema.get(fields.get(i), owner);

            if (next == null) throw new IllegalStateException("The category of '" + path + "' was set to null");

            owner = next;
        }

        return owner;
    }

    private static Object copy(Object value) {
        return value instanceof List<?> elements ? new ArrayList<>(elements) : value;
    }
}
