package com.macuguita.assembler_core.impl.config;

import java.nio.file.Path;

import net.fabricmc.loader.api.FabricLoader;

/**
 * The config directory of the loader the game runs with. A loader's classes are only loaded when it is asked, so this
 * one works on each of them.
 */
final class ConfigDirectory {
    private ConfigDirectory() {}

    static Path get() {
        try {
            return FabricLoader.getInstance().getConfigDir();
        } catch (NoClassDefFoundError notFabric) {
            try {
                return NeoForge.get();
            } catch (NoClassDefFoundError notNeoForge) {
                return Forge.get();
            }
        }
    }

    // Both loaders call the class FMLPaths, so each is named in full and kept in a class of its own
    private static final class NeoForge {
        static Path get() {
            return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
        }
    }

    private static final class Forge {
        static Path get() {
            return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();
        }
    }
}
