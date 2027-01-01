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
    private final String key;
    private final String filePath;
    private final List<String> comment;
    private final List<ConfigNode> children;

    ConfigCategory(@Nullable Field field, String path, String key, String filePath, List<String> comment,
            List<ConfigNode> children) {
        this.field = field;
        this.path = path;
        this.key = key;
        this.filePath = filePath;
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

    public List<ConfigNode> children() {
        return children;
    }
}
