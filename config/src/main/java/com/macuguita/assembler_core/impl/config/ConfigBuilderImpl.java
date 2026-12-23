package com.macuguita.assembler_core.impl.config;

import java.nio.file.Path;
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

    private final Path configDirectory;
    private final String modId;
    private final Supplier<T> defaults;
    private final List<Consumer<? super T>> listeners = new ArrayList<>();
    private String name = "";
    private String folder = "";

    public ConfigBuilderImpl(Path configDirectory, String modId, Supplier<T> defaults) {
        if (!FILE_PART.matcher(modId).matches()) throw new IllegalArgumentException("Not a mod id: " + modId);

        this.configDirectory = configDirectory;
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
    public ConfigBuilder<T> folder(String folder) {
        Objects.requireNonNull(folder, "folder");

        // Checked part by part, which also keeps the path inside the config directory
        for (String part : folder.split("/", -1)) {
            if (!FILE_PART.matcher(part).matches()) throw new IllegalArgumentException("Not a folder: " + folder);
        }

        this.folder = folder;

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
        Path directory = configDirectory.resolve(folder);
        ConfigFileImpl<T> file = new ConfigFileImpl<>(modId, name, directory.resolve(fileName), defaults, listeners);
        ConfigRegistry.add(file);
        file.load();

        return file;
    }
}
