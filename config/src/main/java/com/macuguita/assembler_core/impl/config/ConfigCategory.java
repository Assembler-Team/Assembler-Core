package com.macuguita.assembler_core.impl.config;

import java.lang.reflect.Field;
import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * A class of settings.
 */
public final class ConfigCategory implements ConfigNode {
    // Null for the root, which no field leads to
    private final @Nullable Field field;
    private final String path;
    private final List<String> comment;
    private final List<ConfigNode> children;

    ConfigCategory(@Nullable Field field, String path, List<String> comment, List<ConfigNode> children) {
        this.field = field;
        this.path = path;
        this.comment = comment;
        this.children = List.copyOf(children);
    }

    @Override
    public String name() {
        return field == null ? "" : field.getName();
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public List<String> comment() {
        return comment;
    }

    public List<ConfigNode> children() {
        return children;
    }
}
