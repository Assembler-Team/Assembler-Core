package com.macuguita.assembler_core.client.impl.fabric;

//? if fabric {
import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.macuguita.assembler_core.client.impl.config.ConfigScreen;
import com.macuguita.assembler_core.impl.config.ConfigRegistry;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

/**
 * Gives Mod Menu the config screens of every mod. An entrypoint only Mod Menu asks for, so that nothing loads this class
 * without it.
 */
@ApiStatus.Internal
public final class ModMenuIntegration implements ModMenuApi {
    // Assembler Core has no settings. Before 26.1, the default factory still gets it a config button, one that does
    // nothing. Later versions of Mod Menu give no button by default, and some crash on null
    //? if <26.1 {
    @Override
    public @Nullable ConfigScreenFactory<?> getModConfigScreenFactory() {
        return null;
    }
    //?}

    @Override
    public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        // A view, as some versions of Mod Menu ask once, before every mod has registered its config
        return new AbstractMap<>() {
            @Override
            public Set<Entry<String, ConfigScreenFactory<?>>> entrySet() {
                Map<String, ConfigScreenFactory<?>> factories = new LinkedHashMap<>();

                for (String modId : ConfigRegistry.modIds()) {
                    factories.put(modId, parent -> new ConfigScreen(parent, modId, ConfigRegistry.of(modId)));
                }

                return factories.entrySet();
            }
        };
    }
}
//?}
