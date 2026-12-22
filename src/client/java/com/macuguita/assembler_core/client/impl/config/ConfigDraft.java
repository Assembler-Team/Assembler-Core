package com.macuguita.assembler_core.client.impl.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.macuguita.assembler_core.impl.config.ConfigCategory;
import com.macuguita.assembler_core.impl.config.ConfigFileImpl;
import com.macuguita.assembler_core.impl.config.ConfigNode;
import com.macuguita.assembler_core.impl.config.ConfigOption;

/**
 * The values of a file as edited on the screen, which reach the config only when confirmed.
 */
final class ConfigDraft {
    private final ConfigFileImpl<?> file;
    private final Map<ConfigOption, Object> original = new LinkedHashMap<>();
    private final Map<ConfigOption, Object> values = new LinkedHashMap<>();

    ConfigDraft(ConfigFileImpl<?> file) {
        this.file = file;
        collect(file.schema());
    }

    private void collect(ConfigCategory category) {
        for (ConfigNode node : category.children()) {
            if (node instanceof ConfigCategory child) {
                collect(child);
            } else if (node instanceof ConfigOption option) {
                Object value = option.read(file.get());
                original.put(option, value);
                values.put(option, value);
            }
        }
    }

    String keyPrefix() {
        return ConfigNames.keyPrefix(file.modId(), file.name());
    }

    ConfigFileImpl<?> file() {
        return file;
    }

    Object get(ConfigOption option) {
        return Objects.requireNonNull(values.get(option), option.path());
    }

    void set(ConfigOption option, Object value) {
        values.put(option, value);
    }

    void reset() {
        values.replaceAll((option, value) -> option.defaultValue());
    }

    boolean needsRestart() {
        return values.entrySet().stream().anyMatch(entry -> entry.getKey().restartRequired()
                && !entry.getValue().equals(original.get(entry.getKey())));
    }

    // Only what was changed here, so that changes made by the mod in the meantime stay
    void apply() {
        boolean changed = false;

        for (Map.Entry<ConfigOption, Object> entry : values.entrySet()) {
            if (entry.getValue().equals(original.get(entry.getKey()))) continue;

            entry.getKey().write(file.get(), entry.getValue());
            changed = true;
        }

        if (!changed) return;

        file.save();
        file.changed();
    }
}
