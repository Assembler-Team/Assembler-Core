package com.macuguita.mod_assembler.client.impl.text.effect;

import java.util.Collections;
import java.util.Locale;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import com.macuguita.mod_assembler.client.impl.ModAssemblerConstants;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public record ImGuiTextEffectImpl(ResourceLocation id, SortedMap<String, String> macros) implements ImGuiTextEffect {
    private static final Pattern NAME = Pattern.compile("[A-Z][A-Z0-9_]*");

    public static ImGuiTextEffect create(ResourceLocation id) {
        return new ImGuiTextEffectImpl(id, Collections.emptySortedMap());
    }

    public static ImGuiTextEffect builtin(String name) {
        return create(ResourceLocation.fromNamespaceAndPath(ModAssemblerConstants.MOD_ID, name));
    }

    @Override
    public ImGuiTextEffect withValue(String name, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Value must be finite: " + value);

        return with(name, Float.toString(value));
    }

    @Override
    public ImGuiTextEffect withColor(String name, int rgb) {
        return with(name, String.format(Locale.ROOT, "(vec3(%d, %d, %d) / 255.0)",
                rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF));
    }

    private ImGuiTextEffect with(String name, String value) {
        Objects.requireNonNull(name, "name");

        if (!NAME.matcher(name).matches()) throw new IllegalArgumentException("Not a macro name: " + name);

        SortedMap<String, String> changed = new TreeMap<>(macros);
        changed.put(name, value);

        return new ImGuiTextEffectImpl(id, Collections.unmodifiableSortedMap(changed));
    }
}
