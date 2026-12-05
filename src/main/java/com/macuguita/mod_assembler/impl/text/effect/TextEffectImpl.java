package com.macuguita.mod_assembler.impl.text.effect;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.macuguita.mod_assembler.api.text.TextEffect;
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
public record TextEffectImpl(ResourceLocation id, SortedMap<String, Float> values,
        SortedMap<String, Integer> colors) implements TextEffect {
    // Where a serialized style keeps its effects
    public static final String KEY = ModAssemblerConstants.MOD_ID + ":effects";
    // Each combination is a shader of its own, so styles from outside cannot ask for any number
    private static final int MAX_SERIALIZED = 8;
    private static final Pattern NAME = Pattern.compile("[A-Z][A-Z0-9_]*");
    private static final Set<String> RESERVED_MACROS = Set.of(
            "SHADOW_PASS", "PIPELINE", "LOCATIONS", "FULL_BRIGHT", "PI", "TAU");

    private static final Codec<String> NAME_CODEC = Codec.STRING.flatXmap(
            TextEffectImpl::checkName, TextEffectImpl::checkName);
    private static final Codec<Float> VALUE_CODEC = Codec.FLOAT.flatXmap(
            TextEffectImpl::checkValue, TextEffectImpl::checkValue);
    private static final Codec<TextEffectImpl> FULL_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(TextEffectImpl::id),
            Codec.unboundedMap(NAME_CODEC, VALUE_CODEC).optionalFieldOf("values", Map.of())
                    .forGetter(TextEffectImpl::values),
            Codec.unboundedMap(NAME_CODEC, TextColor.CODEC).optionalFieldOf("colors", Map.of())
                    .forGetter(TextEffectImpl::textColors)
    ).apply(instance, TextEffectImpl::read));
    // An effect without values can be given as its id alone. It is always written in full, as lists in NBT could not
    // mix the two on older versions
    private static final Codec<TextEffect> CODEC = Codec.either(ResourceLocation.CODEC, FULL_CODEC).xmap(
            either -> either.map(TextEffectImpl::create, Function.identity()),
            effect -> Either.right((TextEffectImpl) effect));
    public static final Codec<List<TextEffect>> LIST_CODEC = CODEC.listOf().flatXmap(
            TextEffectImpl::checkCount, TextEffectImpl::checkCount);

    public static TextEffect create(ResourceLocation id) {
        return new TextEffectImpl(id, Collections.emptySortedMap(), Collections.emptySortedMap());
    }

    public static TextEffect builtin(String name) {
        return create(ResourceLocation.fromNamespaceAndPath(ModAssemblerConstants.MOD_ID, name));
    }

    @Override
    public TextEffect withValue(String name, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Value must be finite: " + value);

        requireName(name);

        return new TextEffectImpl(id, put(values, name, normalizeZero(value)), remove(colors, name));
    }

    @Override
    public TextEffect withColor(String name, int rgb) {
        requireName(name);

        return new TextEffectImpl(id, remove(values, name), put(colors, name, rgb & 0xFFFFFF));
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

    private static TextEffectImpl read(ResourceLocation id, Map<String, Float> values,
            Map<String, TextColor> colors) {
        SortedMap<String, Integer> rgb = new TreeMap<>();
        colors.forEach((name, color) -> rgb.put(name, color.getValue()));
        SortedMap<String, Float> numbers = new TreeMap<>();
        values.forEach((name, value) -> {
            // A name can only mean one thing
            if (!rgb.containsKey(name)) numbers.put(name, normalizeZero(value));
        });

        return new TextEffectImpl(id, Collections.unmodifiableSortedMap(numbers),
                Collections.unmodifiableSortedMap(rgb));
    }

    private static float normalizeZero(float value) {
        return value == 0.0F ? 0.0F : value;
    }

    private static boolean validName(String name) {
        return NAME.matcher(name).matches()
                && !name.startsWith("GL_")
                && !name.contains("__")
                && !RESERVED_MACROS.contains(name);
    }

    private static void requireName(String name) {
        Objects.requireNonNull(name, "name");

        if (!validName(name)) throw new IllegalArgumentException("Not a valid macro name: " + name);
    }

    private static DataResult<String> checkName(String name) {
        return validName(name)
                ? DataResult.success(name)
                : DataResult.error(() -> "Not a valid macro name: " + name);
    }

    private static DataResult<Float> checkValue(Float value) {
        return Float.isFinite(value)
                ? DataResult.success(normalizeZero(value))
                : DataResult.error(() -> "Value must be finite: " + value);
    }

    private static DataResult<List<TextEffect>> checkCount(List<TextEffect> effects) {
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
