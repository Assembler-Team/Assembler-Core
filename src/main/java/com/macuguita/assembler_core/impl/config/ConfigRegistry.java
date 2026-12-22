package com.macuguita.assembler_core.impl.config;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Every registered config. Mods may register from different threads while the game starts.
 */
public final class ConfigRegistry {
    private static final List<ConfigFileImpl<?>> FILES = new CopyOnWriteArrayList<>();

    // Told about mods that register after the loaders asked
    private static final List<Consumer<String>> LISTENERS = new ArrayList<>();

    private ConfigRegistry() {}

    /** Runs an action for every mod with a config, including those that register one later. */
    public static synchronized void forEachModId(Consumer<String> action) {
        LISTENERS.add(action);
        modIds().forEach(action);
    }

    static synchronized void add(ConfigFileImpl<?> file) {
        for (ConfigFileImpl<?> other : FILES) {
            boolean sameName = other.modId().equals(file.modId()) && other.name().equals(file.name());

            if (sameName || other.path().equals(file.path())) {
                throw new IllegalStateException("A config was already registered for " + file.path());
            }
        }

        boolean first = of(file.modId()).isEmpty();
        FILES.add(file);

        if (first) LISTENERS.forEach(listener -> listener.accept(file.modId()));
    }

    /** The configs of a mod, in the order they were registered. */
    public static List<ConfigFileImpl<?>> of(String modId) {
        List<ConfigFileImpl<?>> files = new ArrayList<>();

        for (ConfigFileImpl<?> file : FILES) {
            if (file.modId().equals(modId)) files.add(file);
        }

        return files;
    }

    /** The mods that have a config. */
    public static Set<String> modIds() {
        Set<String> modIds = new LinkedHashSet<>();

        for (ConfigFileImpl<?> file : FILES) {
            modIds.add(file.modId());
        }

        return modIds;
    }
}
