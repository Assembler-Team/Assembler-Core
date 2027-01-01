package com.macuguita.assembler_core.impl.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.macuguita.assembler_core.api.config.ConfigRange;
import com.macuguita.assembler_core.impl.config.toml.TomlTable;
import com.macuguita.assembler_core.impl.config.toml.TomlWriter;

/**
 * Converts between the settings of an instance and the tables of a file.
 */
public final class ConfigValues {
    private static final Pattern COLOR = Pattern.compile("#?[0-9A-Fa-f]{6}");

    private ConfigValues() {}

    public static TomlTable write(ConfigCategory category, Object root) {
        TomlTable table = new TomlTable();

        for (ConfigNode node : category.children()) {
            List<String> comment = new ArrayList<>(node.comment());

            if (node instanceof ConfigCategory child) {
                table.put(node.key(), write(child, root));
            } else if (node instanceof ConfigOption option) {
                hint(option).ifPresent(comment::add);
                // Last, so that it stands right above the value it is compared with
                comment.add("Default: " + TomlWriter.writeValue(toToml(option, option.defaultValue())));
                table.put(node.key(), toToml(option, option.read(root)));
            }

            if (!comment.isEmpty()) table.comment(node.key(), String.join("\n", comment));
        }

        return table;
    }

    /**
     * Sets every setting of {@code root} from a table. A setting that is missing or not valid takes its default.
     *
     * @param warnings told about each value that was not used as written
     */
    public static void read(ConfigCategory category, Object root, TomlTable table, Consumer<String> warnings) {
        for (ConfigNode node : category.children()) {
            Object written = table.get(node.key());

            if (node instanceof ConfigCategory child) {
                if (written != null && !(written instanceof TomlTable)) {
                    warnings.accept("'" + node.filePath() + "' should be a table");
                }

                read(child, root, written instanceof TomlTable childTable ? childTable : new TomlTable(), warnings);
            } else if (node instanceof ConfigOption option) {
                option.write(root, written == null ? option.defaultValue() : value(option, written, warnings));
            }
        }
    }

    private static Optional<String> hint(ConfigOption option) {
        ConfigRange range = option.range();

        if (range != null) return Optional.of("Range: " + bound(range.min()) + " to " + bound(range.max()));

        if (option.type() == ValueType.ENUM) {
            return Optional.of("Values: " + option.constants().stream().map(Enum::name)
                    .collect(Collectors.joining(", ")));
        }

        return Optional.empty();
    }

    private static String bound(double bound) {
        return bound == Math.rint(bound) && Math.abs(bound) < 1.0E15 ? Long.toString((long) bound)
                : Double.toString(bound);
    }

    // A value of the setting, which for a list is all its elements
    private static Object toToml(ConfigOption option, Object value) {
        return value instanceof List<?> list
                ? list.stream().map(element -> toToml(option.type(), element)).toList()
                : toToml(option.type(), value);
    }

    private static Object toToml(ValueType type, Object value) {
        return switch (type) {
            case BOOLEAN, LONG, DOUBLE, STRING -> value;
            case INTEGER -> ((Integer) value).longValue();
            // Through text, so that 0.1F is not written as 0.10000000149011612
            case FLOAT -> Double.parseDouble(Float.toString((Float) value));
            case ENUM -> ((Enum<?>) value).name();
            case COLOR -> String.format(Locale.ROOT, "#%06X", (Integer) value & 0xFFFFFF);
        };
    }

    private static Object value(ConfigOption option, Object written, Consumer<String> warnings) {
        if (!option.isList()) {
            return element(option, written, warnings).orElseGet(() -> {
                warnings.accept("'" + option.filePath() + "' is not a valid value: " + written);

                return option.defaultValue();
            });
        }

        if (!(written instanceof List<?> list)) {
            warnings.accept("'" + option.filePath() + "' should be a list");

            return option.defaultValue();
        }

        List<Object> values = new ArrayList<>(list.size());

        for (Object element : list) {
            element(option, element, warnings).ifPresentOrElse(values::add,
                    () -> warnings.accept("'" + option.filePath() + "' holds an invalid value: " + element));
        }

        return values;
    }

    private static Optional<Object> element(ConfigOption option, Object written, Consumer<String> warnings) {
        return switch (option.type()) {
            case BOOLEAN -> written instanceof Boolean ? Optional.of(written) : Optional.empty();
            case STRING -> written instanceof String ? Optional.of(written) : Optional.empty();
            case ENUM -> option.constants().stream()
                    .filter(constant -> written instanceof String name && constant.name().equalsIgnoreCase(name))
                    .findFirst()
                    .map(Object.class::cast);
            case COLOR -> color(written);
            case INTEGER, LONG, FLOAT, DOUBLE -> number(option, written, warnings);
        };
    }

    private static Optional<Object> color(Object written) {
        if (written instanceof Long number && number >= 0 && number <= 0xFFFFFF) {
            return Optional.of(number.intValue());
        }

        if (written instanceof String string && COLOR.matcher(string).matches()) {
            return Optional.of(Integer.parseInt(string.substring(string.length() - 6), 16));
        }

        return Optional.empty();
    }

    private static Optional<Object> number(ConfigOption option, Object written, Consumer<String> warnings) {
        boolean whole = option.type() == ValueType.INTEGER || option.type() == ValueType.LONG;

        // A decimal number may be written without its point, but not the other way around
        if (!(written instanceof Long) && (whole || !(written instanceof Double))) return Optional.empty();

        Number number = (Number) written;
        Number clamped = clamp(option, number);

        if (!clamped.equals(number)) warnings.accept("'" + option.filePath() + "' is out of range: " + written);

        return switch (option.type()) {
            case INTEGER -> clamped.longValue() == clamped.intValue()
                    ? Optional.of(clamped.intValue()) : Optional.empty();
            case LONG -> Optional.of(clamped.longValue());
            case FLOAT -> Optional.of(clamped.floatValue());
            default -> Optional.of(clamped.doubleValue());
        };
    }

    private static Number clamp(ConfigOption option, Number number) {
        ConfigRange range = option.range();

        if (range == null) return number;

        double value = number.doubleValue();

        // A value that is not a number is in no range
        if (Double.isNaN(value)) return ((Number) option.defaultValue()).doubleValue();

        if (value >= range.min() && value <= range.max()) return number;

        double bound = value < range.min() ? range.min() : range.max();

        return number instanceof Long ? (Number) (long) bound : (Number) bound;
    }
}
