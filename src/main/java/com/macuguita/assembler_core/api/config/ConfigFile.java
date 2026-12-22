package com.macuguita.assembler_core.api.config;

import java.nio.file.Path;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * The registered settings of a mod and the file they are kept in, made by {@link AssemblerConfigs}.
 *
 * <p>Failures to read or write the file are logged rather than thrown, and leave the values as they were. Use it from
 * one thread, which on a client is the render thread.
 *
 * @param <T> the class of the settings
 */
@ApiStatus.NonExtendable
public interface ConfigFile<T> {
    /**
     * @return the settings, always the same instance, whose fields change when the file is read or the screen is
     *         confirmed
     */
    @Contract(pure = true)
    T get();

    /**
     * Writes the current values to the file. Call it after changing them from code.
     */
    void save();

    /**
     * Reads the file again. Settings that are missing or not valid take their default, and the file is rewritten to
     * match; a file that is not valid TOML is kept next to it with the extension {@code .bak}.
     */
    void load();

    /**
     * @return the mod the settings belong to
     */
    @Contract(pure = true)
    String modId();

    /**
     * @return where the file is
     */
    @Contract(pure = true)
    Path path();
}
