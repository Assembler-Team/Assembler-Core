package com.macuguita.assembler_core.api.toml;

import java.math.BigInteger;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import com.macuguita.assembler_core.impl.config.toml.TomlException;
import com.macuguita.assembler_core.impl.config.toml.TomlParser;
import com.macuguita.assembler_core.impl.config.toml.TomlTable;
import com.macuguita.assembler_core.impl.config.toml.TomlWriter;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;

/**
 * Lets a {@link com.mojang.serialization.Codec} read and write TOML, as {@link com.mojang.serialization.JsonOps} does
 * for JSON.
 *
 * <p>Usage:
 * <pre>
 * write: CODEC.encodeStart(TomlOps.INSTANCE, value).flatMap(TomlOps::write)    // DataResult&lt;String&gt;
 * read:  TomlOps.parse(text).flatMap(toml -&gt; CODEC.parse(TomlOps.INSTANCE, toml))
 * </pre>
 *
 * <p>A value is a {@link String}, {@link Long}, {@link Double}, {@link Boolean}, {@code java.time} date or time,
 * {@link List} of values, or for a table, a {@link Map} from strings to values in the order of the file. Values are
 * never modified; operations return changed copies.
 *
 * <p>Some things to keep in mind:
 * <ul>
 * <li>A document is a table, so only what a codec encodes as a map can be written as one.
 * <li>TOML has no null. {@link #empty()} is left out of tables when they are written, and cannot be in a list.
 * <li>Dates and times are read as strings. Codecs cannot create them, so they write strings instead.
 * <li>Comments are not kept.
 * </ul>
 *
 * <p>With registry entries, wrap it as any other: {@code registries.createSerializationContext(TomlOps.INSTANCE)}, or
 * {@code RegistryOps.create(TomlOps.INSTANCE, registries)} on 1.20.1.
 *
 * <p>For the settings of a mod, {@link com.macuguita.assembler_core.api.config.AssemblerConfigs} is simpler and comes
 * with a screen.
 */
public final class TomlOps implements DynamicOps<Object> {
    public static final TomlOps INSTANCE = new TomlOps();

    private static final Object EMPTY = new Object() {
        @Override
        public String toString() {
            return "empty";
        }
    };

    private TomlOps() {}

    /**
     * Reads a TOML 1.0 document.
     *
     * @param document the text of the document
     * @return its root table, or an error naming the line that is not valid
     */
    public static DataResult<Object> parse(String document) {
        Objects.requireNonNull(document, "document");

        try {
            return DataResult.success(fromTable(TomlParser.parse(document)));
        } catch (TomlException e) {
            String message = String.valueOf(e.getMessage());

            return DataResult.error(() -> message);
        }
    }

    /**
     * Writes a table as a TOML document.
     *
     * @param table the root table, such as a codec encoded it
     * @return the text of the document, or an error if the value is not a table or holds something TOML cannot express
     */
    public static DataResult<String> write(Object table) {
        Objects.requireNonNull(table, "table");

        if (!(table instanceof Map<?, ?> map)) return DataResult.error(() -> "Not a table: " + table);

        try {
            return DataResult.success(TomlWriter.write(toTable(map)));
        } catch (IllegalArgumentException e) {
            String message = String.valueOf(e.getMessage());

            return DataResult.error(() -> message);
        }
    }

    private static Object fromToml(Object value) {
        if (value instanceof TomlTable table) return fromTable(table);
        if (value instanceof List<?> list) return list.stream().map(TomlOps::fromToml).toList();

        return value;
    }

    private static Object fromTable(TomlTable table) {
        Map<String, Object> map = new LinkedHashMap<>();
        table.values().forEach((key, value) -> map.put(key, fromToml(value)));

        return Collections.unmodifiableMap(map);
    }

    private static TomlTable toTable(Map<?, ?> map) {
        TomlTable table = new TomlTable();

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getValue() != EMPTY) table.put(String.valueOf(entry.getKey()), toToml(entry.getValue()));
        }

        return table;
    }

    private static Object toToml(Object value) {
        if (value instanceof Map<?, ?> map) return toTable(map);
        if (value instanceof List<?> list) return list.stream().map(TomlOps::toToml).toList();
        if (value instanceof Number number) return number(number);
        if (value instanceof String || value instanceof Boolean || value instanceof Temporal) return value;

        throw new IllegalArgumentException("TOML cannot express " + value);
    }

    // The two kinds of numbers TOML has
    private static Object number(Number number) {
        if (number instanceof Long || number instanceof Double) return number;
        if (number instanceof Integer || number instanceof Short || number instanceof Byte) return number.longValue();
        if (number instanceof BigInteger integer && integer.bitLength() < Long.SIZE) return integer.longValue();
        // Through text, so that 0.1F does not become 0.10000000149011612
        if (number instanceof Float) return Double.parseDouble(number.toString());

        return number.doubleValue();
    }

    @Override
    public Object empty() {
        return EMPTY;
    }

    @Override
    public <U> U convertTo(DynamicOps<U> outOps, Object input) {
        if (input instanceof Map<?, ?>) return convertMap(outOps, input);
        if (input instanceof List<?>) return convertList(outOps, input);
        if (input instanceof Boolean bool) return outOps.createBoolean(bool);
        if (input instanceof Long number) return outOps.createLong(number);
        if (input instanceof Double number) return outOps.createDouble(number);
        if (input instanceof Number number) return outOps.createNumeric(number);
        if (input == EMPTY) return outOps.empty();

        return outOps.createString(text(input));
    }

    private static String text(Object value) {
        return value instanceof Temporal ? TomlWriter.writeValue(value) : value.toString();
    }

    @Override
    public DataResult<Number> getNumberValue(Object input) {
        if (input instanceof Number number) return DataResult.success(number);

        return DataResult.error(() -> "Not a number: " + input);
    }

    @Override
    public Object createNumeric(Number number) {
        return number(number);
    }

    @Override
    public DataResult<Boolean> getBooleanValue(Object input) {
        if (input instanceof Boolean bool) return DataResult.success(bool);

        return DataResult.error(() -> "Not a boolean: " + input);
    }

    @Override
    public Object createBoolean(boolean value) {
        return value;
    }

    @Override
    public DataResult<String> getStringValue(Object input) {
        if (input instanceof String || input instanceof Temporal) return DataResult.success(text(input));

        return DataResult.error(() -> "Not a string: " + input);
    }

    @Override
    public Object createString(String value) {
        return value;
    }

    @Override
    public DataResult<Object> mergeToList(Object list, Object value) {
        return mergeToList(list, List.of(value));
    }

    @Override
    public DataResult<Object> mergeToList(Object list, List<Object> values) {
        if (list != EMPTY && !(list instanceof List<?>)) {
            return DataResult.error(() -> "mergeToList called with not a list: " + list, list);
        }

        List<Object> merged = list instanceof List<?> elements ? new ArrayList<>(elements) : new ArrayList<>();
        merged.addAll(values);

        return DataResult.success(Collections.unmodifiableList(merged));
    }

    @Override
    public DataResult<Object> mergeToMap(Object map, Object key, Object value) {
        return mergeEntries(map, Stream.of(Pair.of(key, value)));
    }

    @Override
    public DataResult<Object> mergeToMap(Object map, MapLike<Object> values) {
        return mergeEntries(map, values.entries());
    }

    private static DataResult<Object> mergeEntries(Object map, Stream<Pair<Object, Object>> entries) {
        if (map != EMPTY && !(map instanceof Map<?, ?>)) {
            return DataResult.error(() -> "mergeToMap called with not a map: " + map, map);
        }

        Map<Object, Object> merged = map instanceof Map<?, ?> table ? new LinkedHashMap<>(table) : new LinkedHashMap<>();
        List<Object> badKeys = new ArrayList<>();

        entries.forEach(entry -> {
            if (entry.getFirst() instanceof String key) {
                merged.put(key, entry.getSecond());
            } else {
                badKeys.add(entry.getFirst());
            }
        });

        Object result = Collections.unmodifiableMap(merged);

        if (!badKeys.isEmpty()) return DataResult.error(() -> "Some keys are not strings: " + badKeys, result);

        return DataResult.success(result);
    }

    @Override
    public DataResult<Stream<Pair<Object, Object>>> getMapValues(Object input) {
        if (!(input instanceof Map<?, ?> map)) return DataResult.error(() -> "Not a table: " + input);

        return DataResult.success(map.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue())));
    }

    // The default loses the order of the keys
    @Override
    public DataResult<MapLike<Object>> getMap(Object input) {
        if (!(input instanceof Map<?, ?> map)) return DataResult.error(() -> "Not a table: " + input);

        return DataResult.success(MapLike.forMap(new LinkedHashMap<>(map), this));
    }

    @Override
    public Object createMap(Stream<Pair<Object, Object>> entries) {
        Map<String, Object> map = new LinkedHashMap<>();
        // Other formats may have keys that are not strings, such as numbers
        entries.forEach(entry -> map.put(text(entry.getFirst()), entry.getSecond()));

        return Collections.unmodifiableMap(map);
    }

    @Override
    public DataResult<Stream<Object>> getStream(Object input) {
        if (!(input instanceof List<?> list)) return DataResult.error(() -> "Not a list: " + input);

        return DataResult.success(list.stream().map(element -> element));
    }

    @Override
    public Object createList(Stream<Object> elements) {
        return elements.toList();
    }

    @Override
    public Object remove(Object input, String key) {
        if (!(input instanceof Map<?, ?> map)) return input;

        Map<Object, Object> remaining = new LinkedHashMap<>(map);
        remaining.remove(key);

        return Collections.unmodifiableMap(remaining);
    }

    @Override
    public String toString() {
        return "TOML";
    }
}
