package com.macuguita.assembler_core.impl.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import com.macuguita.assembler_core.api.config.ConfigBuilder;
import com.macuguita.assembler_core.api.config.ConfigFile;

public final class ConfigBuilderImpl<T> implements ConfigBuilder<T> {
    private static final Pattern FILE_PART = Pattern.compile("[a-z0-9_-]+");

    private final String modId;
    private final Supplier<T> defaults;
    private final List<Consumer<? super T>> listeners = new ArrayList<>();
    private String name = "";

    public ConfigBuilderImpl(String modId, Supplier<T> defaults) {
        if (!FILE_PART.matcher(modId).matches()) throw new IllegalArgumentException("Not a mod id: " + modId);

        this.modId = modId;
        this.defaults = defaults;
    }

    @Override
    public ConfigBuilder<T> name(String name) {
        Objects.requireNonNull(name, "name");

        if (!FILE_PART.matcher(name).matches()) throw new IllegalArgumentException("Not a config name: " + name);

        this.name = name;

        return this;
    }

    @Override
    public ConfigBuilder<T> onChange(Consumer<? super T> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));

        return this;
    }

    @Override
    public ConfigFile<T> register() {
        String fileName = name.isEmpty() ? modId + ".toml" : modId + "-" + name + ".toml";
        ConfigFileImpl<T> file = new ConfigFileImpl<>(modId, name, ConfigDirectory.get().resolve(fileName), defaults,
                listeners);
        ConfigRegistry.add(file);
        file.load();

        return file;
    }
}
