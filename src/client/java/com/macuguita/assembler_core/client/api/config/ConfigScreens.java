package com.macuguita.assembler_core.client.api.config;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.impl.config.ConfigScreen;
import com.macuguita.assembler_core.impl.config.ConfigFileImpl;
import com.macuguita.assembler_core.impl.config.ConfigRegistry;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * Screens editing the settings registered with {@link com.macuguita.assembler_core.api.config.AssemblerConfigs}. The
 * loader's mod list opens them on its own; this is for opening one from elsewhere, such as a key or a button.
 *
 * <p>Usage:
 * <pre>
 * ConfigScreens.create(currentScreen, "example").ifPresent(minecraft::setScreen)
 * </pre>
 */
public final class ConfigScreens {
    private ConfigScreens() {}

    /**
     * Creates the config screen of a mod, with a tab for each of its files.
     *
     * @param parent the screen to return to, or {@code null} to return to the game
     * @param modId the mod whose settings to edit
     * @return the screen, empty if the mod has registered no config
     */
    @Contract("_, _ -> new")
    public static Optional<Screen> create(@Nullable Screen parent, String modId) {
        Objects.requireNonNull(modId, "modId");
        List<ConfigFileImpl<?>> files = ConfigRegistry.of(modId);

        return files.isEmpty() ? Optional.empty() : Optional.of(new ConfigScreen(parent, modId, files));
    }
}
