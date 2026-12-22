package com.macuguita.assembler_core.client.impl.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.macuguita.assembler_core.impl.config.ConfigNode;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

//? if fabric {
import net.fabricmc.loader.api.FabricLoader;
//?} elif neoforge {
/*import net.neoforged.fml.ModList;
*///?} else {
/*import net.minecraftforge.fml.ModList;
*///?}

/**
 * What the screen calls mods and settings: a translation if there is one, else something readable made from the name.
 */
final class ConfigNames {
    // Between a small letter and a capital, and before the last capital of an abbreviation
    private static final Pattern WORD_BREAK = Pattern.compile(
            "_+|(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])");

    private ConfigNames() {}

    static Component mod(String modId) {
        //? if fabric {
        String name = FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getName())
                .orElse(modId);
        //?} else {
        /*String name = ModList.get().getModContainerById(modId)
                .map(mod -> mod.getModInfo().getDisplayName())
                .orElse(modId);
        *///?}

        return Component.literal(name);
    }

    static Component translated(String key, String fallbackName) {
        return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(readable(fallbackName));
    }

    /**
     * What the translation keys of a file's settings start with. A named file adds its name, so that two files of a mod
     * can have settings of the same name.
     */
    static String keyPrefix(String modId, String fileName) {
        return fileName.isEmpty() ? "config." + modId : "config." + modId + "." + fileName;
    }

    static Component name(String keyPrefix, ConfigNode node) {
        return translated(keyPrefix + "." + node.path(), node.name());
    }

    /** The translated description of a setting, else the one from its class. */
    static List<Component> description(String keyPrefix, ConfigNode node) {
        String key = keyPrefix + "." + node.path() + ".tooltip";
        List<Component> lines = new ArrayList<>();

        if (Language.getInstance().has(key)) {
            for (String line : Language.getInstance().getOrDefault(key).split("\n")) {
                lines.add(Component.literal(line));
            }
        } else {
            for (String line : node.comment()) {
                lines.add(Component.literal(line));
            }
        }

        return lines;
    }

    static String readable(String name) {
        String spaced = String.join(" ", WORD_BREAK.split(name)).strip();

        if (spaced.isEmpty()) return name;

        // Abbreviations keep their capitals, other words lose them
        List<String> words = new ArrayList<>();

        for (String word : spaced.split(" ")) {
            boolean abbreviation = word.length() > 1 && word.equals(word.toUpperCase(Locale.ROOT))
                    && !name.equals(name.toUpperCase(Locale.ROOT));
            words.add(abbreviation ? word : word.toLowerCase(Locale.ROOT));
        }

        String joined = String.join(" ", words);

        return Character.toUpperCase(joined.charAt(0)) + joined.substring(1);
    }
}
