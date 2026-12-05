package com.macuguita.mod_assembler.impl.text.effect;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;

import com.macuguita.mod_assembler.api.text.ImGuiTextEffect;
import com.macuguita.mod_assembler.impl.ModAssemblerConstants;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

// Only holds names and numbers, never GLSL, as styles also come from servers and commands
@ApiStatus.Internal
public record ImGuiTextEffectImpl(ResourceLocation id, SortedMap<String, Float> values,
        SortedMap<String, Integer> colors) implements ImGuiTextEffect {
    // Where a serialized style keeps its effects
    public static final String KEY = ModAssemblerConstants.MOD_ID + ":effects";
    // Each combination is a shader of its own, so styles from outside cannot ask for any number
    private static final int MAX_SERIALIZED = 8;
    private static final Pattern NAME = Pattern.compile("[A-Z][A-Z0-9_]*");

    private static final Codec<String> NAME_CODEC = Codec.STRING.flatXmap(
            ImGuiTextEffectImpl::checkName, ImGuiTextEffectImpl::checkName);
    private static final Codec<Float> VALUE_CODEC = Codec.FLOAT.flatXmap(
            ImGuiTextEffectImpl::checkValue, ImGuiTextEffectImpl::checkValue);
    private static final Codec<ImGuiTextEffectImpl> FULL_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(ImGuiTextEffectImpl::id),
            Codec.unboundedMap(NAME_CODEC, VALUE_CODEC).optionalFieldOf("values", Map.of())
                    .forGetter(effect -> effect.values()),
            Codec.unboundedMap(NAME_CODEC, TextColor.CODEC).optionalFieldOf("colors", Map.of())
                    .forGetter(ImGuiTextEffectImpl::textColors)
    ).apply(instance, ImGuiTextEffectImpl::read));
    // An effect without values can be given as its id alone. It is always written in full, as lists in NBT could not
    // mix the two on older versions
    private static final Codec<ImGuiTextEffect> CODEC = Codec.either(ResourceLocation.CODEC, FULL_CODEC).xmap(
            either -> either.map(ImGuiTextEffectImpl::create, effect -> effect),
            effect -> Either.right((ImGuiTextEffectImpl) effect));
    public static final Codec<List<ImGuiTextEffect>> LIST_CODEC = CODEC.listOf().flatXmap(
            ImGuiTextEffectImpl::checkCount, ImGuiTextEffectImpl::checkCount);

    public static ImGuiTextEffect create(ResourceLocation id) {
        return new ImGuiTextEffectImpl(id, Collections.emptySortedMap(), Collections.emptySortedMap());
    }

    public static ImGuiTextEffect builtin(String name) {
        return create(ResourceLocation.fromNamespaceAndPath(ModAssemblerConstants.MOD_ID, name));
    }

    @Override
    public ImGuiTextEffect withValue(String name, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Value must be finite: " + value);

        requireName(name);

        return new ImGuiTextEffectImpl(id, put(values, name, value), remove(colors, name));
    }

    @Override
    public ImGuiTextEffect withColor(String name, int rgb) {
        requireName(name);

        return new ImGuiTextEffectImpl(id, remove(values, name), put(colors, name, rgb & 0xFFFFFF));
    }

    // The values as the GLSL macros the effect file reads
    public SortedMap<String, String> macros() {
        SortedMap<String, String> macros = new TreeMap<>();
        values.forEach((name, value) -> macros.put(name, Float.toString(value)));
        colors.forEach((name, rgb) -> macros.put(name, String.format(Locale.ROOT, "(vec3(%d, %d, %d) / 255.0)",
                rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF)));

        return macros;
    }

    private Map<String, TextColor> textColors() {
        SortedMap<String, TextColor> result = new TreeMap<>();
        colors.forEach((name, rgb) -> result.put(name, TextColor.fromRgb(rgb)));

        return result;
    }

    private static ImGuiTextEffectImpl read(ResourceLocation id, Map<String, Float> values,
            Map<String, TextColor> colors) {
        SortedMap<String, Integer> rgb = new TreeMap<>();
        colors.forEach((name, color) -> rgb.put(name, color.getValue()));
        SortedMap<String, Float> numbers = new TreeMap<>(values);
        // A name can only mean one thing
        rgb.keySet().forEach(numbers::remove);

        return new ImGuiTextEffectImpl(id, Collections.unmodifiableSortedMap(numbers),
                Collections.unmodifiableSortedMap(rgb));
    }

    private static void requireName(String name) {
        Objects.requireNonNull(name, "name");

        if (!NAME.matcher(name).matches()) throw new IllegalArgumentException("Not a macro name: " + name);
    }

    private static DataResult<String> checkName(String name) {
        return NAME.matcher(name).matches()
                ? DataResult.success(name)
                : DataResult.error(() -> "Not a macro name: " + name);
    }

    private static DataResult<Float> checkValue(Float value) {
        return Float.isFinite(value)
                ? DataResult.success(value)
                : DataResult.error(() -> "Value must be finite: " + value);
    }

    private static DataResult<List<ImGuiTextEffect>> checkCount(List<ImGuiTextEffect> effects) {
        return effects.size() <= MAX_SERIALIZED
                ? DataResult.success(effects)
                : DataResult.error(() -> "More than " + MAX_SERIALIZED + " text effects");
    }

    private static <T> SortedMap<String, T> put(SortedMap<String, T> map, String name, T value) {
        SortedMap<String, T> changed = new TreeMap<>(map);
        changed.put(name, value);

        return Collections.unmodifiableSortedMap(changed);
    }

    private static <T> SortedMap<String, T> remove(SortedMap<String, T> map, String name) {
        if (!map.containsKey(name)) return map;

        SortedMap<String, T> changed = new TreeMap<>(map);
        changed.remove(name);

        return Collections.unmodifiableSortedMap(changed);
    }
}
