package com.macuguita.assembler_core.impl.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.macuguita.assembler_core.api.config.ConfigFile;
import com.macuguita.assembler_core.impl.config.toml.TomlException;
import com.macuguita.assembler_core.impl.config.toml.TomlParser;
import com.macuguita.assembler_core.impl.config.toml.TomlTable;
import com.macuguita.assembler_core.impl.config.toml.TomlWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConfigFileImpl<T> implements ConfigFile<T> {
    private static final Logger LOGGER = LoggerFactory.getLogger("Assembler Config");

    private final String modId;
    private final String name;
    private final Path path;
    private final T instance;
    private final ConfigCategory schema;
    private final List<Consumer<? super T>> listeners;

    ConfigFileImpl(String modId, String name, Path path, Supplier<T> defaults, List<Consumer<? super T>> listeners) {
        this.modId = modId;
        this.name = name;
        this.path = path;
        this.instance = Objects.requireNonNull(defaults.get(), "The defaults of a config cannot be null");
        this.schema = ConfigSchema.of(instance);
        this.listeners = List.copyOf(listeners);
    }

    @Override
    public T get() {
        return instance;
    }

    @Override
    public String modId() {
        return modId;
    }

    /** The name given to tell the files of a mod apart, empty for its main one. */
    public String name() {
        return name;
    }

    @Override
    public Path path() {
        return path;
    }

    public ConfigCategory schema() {
        return schema;
    }

    @Override
    public void load() {
        String text = "";

        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
            ConfigValues.read(schema, instance, TomlParser.parse(text),
                    warning -> LOGGER.warn("{}: {}", path, warning));
        } catch (NoSuchFileException e) {
            ConfigValues.read(schema, instance, new TomlTable(), LOGGER::warn);
        } catch (TomlException e) {
            Path backup = path.resolveSibling(path.getFileName() + ".bak");
            LOGGER.error("{} is not valid TOML, it was copied to {}", path, backup, e);

            try {
                Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copyFailure) {
                LOGGER.error("Could not back up {}, leaving it as it is", path, copyFailure);
                changed();

                return;
            }
        } catch (IOException e) {
            LOGGER.error("Could not read {}", path, e);
            changed();

            return;
        }

        String written = TomlWriter.write(ConfigValues.write(schema, instance));

        // Adds new settings and comments, without touching a file that already matches
        if (!written.equals(text.replace("\r\n", "\n"))) write(written);

        changed();
    }

    @Override
    public void save() {
        write(TomlWriter.write(ConfigValues.write(schema, instance)));
    }

    /** Tells the listeners that the values changed. */
    public void changed() {
        for (Consumer<? super T> listener : listeners) {
            listener.accept(instance);
        }
    }

    // Through a second file, so that a crash does not leave half of one behind
    private void write(String text) {
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");

        try {
            Files.createDirectories(path.getParent());
            Files.writeString(temporary, text, StandardCharsets.UTF_8);

            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Could not write {}", path, e);
        }
    }
}
