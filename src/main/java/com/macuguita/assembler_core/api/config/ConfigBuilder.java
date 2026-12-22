package com.macuguita.assembler_core.api.config;

import java.util.function.Consumer;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * Registers settings with options, made by {@link AssemblerConfigs#builder}.
 *
 * @param <T> the class of the settings
 */
@ApiStatus.NonExtendable
public interface ConfigBuilder<T> {
    /**
     * Gives the file a name, for a mod with more than one: it is stored as {@code <mod id>-<name>.toml} and has a tab
     * of its own on the screen, translated with {@code config.<mod id>.<name>.title}. The translation keys of its
     * settings include the name too: {@code config.<mod id>.<name>.<path>}.
     *
     * @param name lower case letters, digits, {@code _} and {@code -}
     * @return this builder
     * @throws IllegalArgumentException if the name has other characters or is empty
     */
    @Contract("_ -> this")
    ConfigBuilder<T> name(String name);

    /**
     * Keeps the file in a folder of the config directory, such as one shared by several mods. The name of the file
     * stays the same, and the folder is created if there is none.
     *
     * @param folder lower case letters, digits, {@code _} and {@code -}, with {@code /} between nested folders
     * @return this builder
     * @throws IllegalArgumentException if a folder name is empty or has other characters
     */
    @Contract("_ -> this")
    ConfigBuilder<T> folder(String folder);

    /**
     * Runs an action whenever the values change: after the file is read, including the first time, and after they are
     * confirmed on the config screen.
     *
     * @param listener given the settings
     * @return this builder
     */
    @Contract("_ -> this")
    ConfigBuilder<T> onChange(Consumer<? super T> listener);

    /**
     * Registers the settings and reads their file.
     *
     * @return the settings
     * @throws IllegalArgumentException if the class has a setting that is not supported
     * @throws IllegalStateException if the mod already registered a file of that name
     */
    ConfigFile<T> register();
}
