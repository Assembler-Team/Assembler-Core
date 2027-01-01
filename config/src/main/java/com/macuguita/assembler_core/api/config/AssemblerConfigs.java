package com.macuguita.assembler_core.api.config;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Supplier;

import com.macuguita.assembler_core.impl.config.ConfigBuilderImpl;
import org.jetbrains.annotations.Contract;

/**
 * Registers the settings of mods. A mod describes them as a class; Assembler Core keeps them in a TOML file in the
 * directory it is given, with the default of each setting in a comment above it. With Assembler Core
 * installed, the mod also gets a config screen, opened from the loader's mod list (on Fabric, from Mod Menu, which is
 * optional).
 *
 * <p>Usage:
 * <pre>
 * 1. write a class with a field for each setting, its initial value being the default:
 *        public final class ExampleConfig {
 *            {@literal @}ConfigComment("Whether villagers wave")
 *            public boolean waving = true;
 *            {@literal @}ConfigRange(min = 1, max = 64)
 *            public int distance = 16;
 *            public Colors colors = new Colors();      // a category
 *        }
 * 2. register it once, when the mod is initialized, with the config directory of the loader:
 *        public static final ConfigFile&lt;ExampleConfig&gt; CONFIG = AssemblerConfigs.register(
 *                FabricLoader.getInstance().getConfigDir(), "example", ExampleConfig::new);
 *    (on NeoForge and Forge the directory is FMLPaths.CONFIGDIR.get())
 * 3. read the settings where they are needed: CONFIG.get().distance
 * </pre>
 *
 * <p>Settings are the fields of the class that are neither static nor transient, whatever their access. Their types may
 * be {@code boolean}, {@code int}, {@code long}, {@code float}, {@code double} (or their boxes), {@link String}, an
 * enum, a {@link java.util.List} of any of these, or another class of settings, which becomes a category. Records,
 * arrays, maps and {@code final} fields are not supported. A setting cannot be {@code null}. In the file a setting has
 * the name of its field, unless it is given another with {@link ConfigName}.
 *
 * <p>The names and comments on the screen can be translated with the keys
 * {@code config.<mod id>.<path>} and {@code config.<mod id>.<path>.tooltip}, where the path is that of the field, such
 * as {@code colors.background}. Without a translation the name is made from that of the field. For a file with a
 * {@linkplain ConfigBuilder#name name}, the keys start with {@code config.<mod id>.<name>} instead.
 *
 * <p>Registering is safe on a dedicated server, which keeps the file but has no screen. Nothing is synchronized
 * between server and clients.
 *
 * @see ConfigName
 * @see ConfigComment
 * @see ConfigRange
 * @see ConfigColor
 * @see ConfigPicker
 * @see ConfigRestartRequired
 */
public final class AssemblerConfigs {
    private AssemblerConfigs() {}

    /**
     * Registers the settings of a mod and reads its file, {@code <mod id>.toml}, creating it if there is none.
     *
     * @param <T> the class of the settings
     * @param configDirectory where the file is kept, usually the config directory of the loader
     * @param modId the mod the settings belong to
     * @param defaults creates an instance holding the default values, a new one each time
     * @return the settings
     * @throws IllegalArgumentException if the class has a setting that is not supported
     * @throws IllegalStateException if the mod already registered a file of that name
     */
    public static <T> ConfigFile<T> register(Path configDirectory, String modId, Supplier<T> defaults) {
        return builder(configDirectory, modId, defaults).register();
    }

    /**
     * Like {@link #register(Path, String, Supplier)}, with more options.
     *
     * @param <T> the class of the settings
     * @param configDirectory where the file is kept, usually the config directory of the loader
     * @param modId the mod the settings belong to
     * @param defaults creates an instance holding the default values, a new one each time
     * @return a builder, to finish with {@link ConfigBuilder#register()}
     */
    @Contract(value = "_, _, _ -> new", pure = true)
    public static <T> ConfigBuilder<T> builder(Path configDirectory, String modId, Supplier<T> defaults) {
        Objects.requireNonNull(configDirectory, "configDirectory");
        Objects.requireNonNull(modId, "modId");
        Objects.requireNonNull(defaults, "defaults");

        return new ConfigBuilderImpl<>(configDirectory, modId, defaults);
    }
}
