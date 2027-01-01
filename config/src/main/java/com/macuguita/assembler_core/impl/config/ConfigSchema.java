package com.macuguita.assembler_core.impl.config;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.macuguita.assembler_core.api.config.ConfigColor;
import com.macuguita.assembler_core.api.config.ConfigComment;
import com.macuguita.assembler_core.api.config.ConfigName;
import com.macuguita.assembler_core.api.config.ConfigPicker;
import com.macuguita.assembler_core.api.config.ConfigRange;
import com.macuguita.assembler_core.api.config.ConfigRestartRequired;
import org.jspecify.annotations.Nullable;

/**
 * Reads the settings of a config class from an instance holding the defaults, rejecting what is not supported.
 */
public final class ConfigSchema {
    private ConfigSchema() {}

    public static ConfigCategory of(Object defaults) {
        Deque<Class<?>> seen = new ArrayDeque<>();
        ConfigCategory root = category(null, defaults, List.of(), "", "", "", List.of(), false, seen);

        if (root.children().isEmpty()) {
            throw new IllegalArgumentException(defaults.getClass().getName() + " has no settings");
        }

        return root;
    }

    private static ConfigCategory category(@Nullable Field field, Object instance, List<Field> fields, String path,
            String key, String filePath, List<String> comment, boolean restartRequired, Deque<Class<?>> seen) {
        Class<?> type = instance.getClass();

        if (seen.contains(type)) {
            throw new IllegalArgumentException("The category '" + path + "' contains itself");
        }

        seen.push(type);
        List<ConfigNode> children = new ArrayList<>();
        Set<String> keys = new HashSet<>();

        for (Field child : fieldsOf(type)) {
            String childPath = join(path, child.getName());
            String childKey = key(child, childPath);

            if (!keys.add(childKey)) throw unsupported(childPath, "another one is also called '" + childKey + "'");

            children.add(node(child, instance, append(fields, child), childPath, childKey, join(filePath, childKey),
                    restartRequired, seen));
        }

        seen.pop();

        return new ConfigCategory(field, path, key, filePath, comment, children);
    }

    private static String join(String path, String name) {
        return path.isEmpty() ? name : path + "." + name;
    }

    private static String key(Field field, String path) {
        ConfigName name = field.getAnnotation(ConfigName.class);

        if (name == null) return field.getName();

        if (name.value().isBlank()) throw unsupported(path, "its name in the file is blank");

        return name.value();
    }

    private static ConfigNode node(Field field, Object owner, List<Field> fields, String path, String key,
            String filePath, boolean restartRequired, Deque<Class<?>> seen) {
        if (Modifier.isFinal(field.getModifiers())) throw unsupported(path, "it is final");

        if (!field.trySetAccessible()) throw unsupported(path, "its module does not open the package");

        Object value = get(field, owner);

        if (value == null) throw unsupported(path, "it has no default value");

        ConfigComment commentAnnotation = field.getAnnotation(ConfigComment.class);
        List<String> comment = commentAnnotation == null ? List.of() : List.of(commentAnnotation.value());
        boolean restart = restartRequired || field.isAnnotationPresent(ConfigRestartRequired.class);
        boolean list = field.getType() == List.class || field.getType() == ArrayList.class;
        Class<?> valueClass = list ? elementClass(field, path) : field.getType();
        ValueType type = valueType(valueClass);

        if (type == null) {
            if (list) throw unsupported(path, "lists of " + valueClass.getName() + " are not supported");

            checkCategory(valueClass, path);
            rejectAnnotations(field, path);

            return category(field, value, fields, path, key, filePath, comment, restart, seen);
        }

        if (field.isAnnotationPresent(ConfigColor.class)) {
            if (type != ValueType.INTEGER) throw unsupported(path, "only an int can be a color");

            type = ValueType.COLOR;
        }

        ConfigRange range = field.getAnnotation(ConfigRange.class);

        if (range != null && (!type.isNumber() || !(range.min() <= range.max()))) {
            throw unsupported(path, "its range needs a number and a minimum no larger than the maximum");
        }

        ConfigPicker picker = field.getAnnotation(ConfigPicker.class);

        if (picker != null && type != ValueType.STRING) throw unsupported(path, "only a String can have a picker");

        List<Enum<?>> constants = new ArrayList<>();

        if (type == ValueType.ENUM) {
            for (Object constant : valueClass.getEnumConstants()) {
                constants.add((Enum<?>) constant);
            }

            if (constants.isEmpty()) throw unsupported(path, "its enum has no values");
        }

        if (value instanceof List<?> elements && elements.stream().anyMatch(element -> element == null)) {
            throw unsupported(path, "its default holds null");
        }

        Object defaultValue = value instanceof List<?> elements ? new ArrayList<>(elements) : value;

        return new ConfigOption(fields, path, key, filePath, comment, type, list, List.copyOf(constants), range,
                picker == null ? null : picker.value(), restart, defaultValue);
    }

    private static @Nullable ValueType valueType(Class<?> type) {
        if (type == boolean.class || type == Boolean.class) return ValueType.BOOLEAN;
        if (type == int.class || type == Integer.class) return ValueType.INTEGER;
        if (type == long.class || type == Long.class) return ValueType.LONG;
        if (type == float.class || type == Float.class) return ValueType.FLOAT;
        if (type == double.class || type == Double.class) return ValueType.DOUBLE;
        if (type == String.class) return ValueType.STRING;
        if (type.isEnum()) return ValueType.ENUM;

        return null;
    }

    private static Class<?> elementClass(Field field, String path) {
        if (field.getGenericType() instanceof ParameterizedType parameterized) {
            Type element = parameterized.getActualTypeArguments()[0];

            if (element instanceof Class<?> elementClass) return elementClass;
        }

        throw unsupported(path, "the type of its elements has to be named");
    }

    private static void checkCategory(Class<?> type, String path) {
        String name = type.getName();

        if (type.isPrimitive() || type.isArray() || type.isRecord() || type.isInterface()
                || Modifier.isAbstract(type.getModifiers()) || name.startsWith("java.") || name.startsWith("javax.")
                || name.startsWith("net.minecraft.")) {
            throw unsupported(path, "the type " + type.getTypeName() + " is not supported");
        }
    }

    private static void rejectAnnotations(Field field, String path) {
        if (field.isAnnotationPresent(ConfigRange.class) || field.isAnnotationPresent(ConfigColor.class)
                || field.isAnnotationPresent(ConfigPicker.class)) {
            throw unsupported(path, "a category can only have a name, a comment and require a restart");
        }
    }

    // Those of superclasses first
    private static List<Field> fieldsOf(Class<?> type) {
        List<Field> fields = new ArrayList<>();

        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            List<Field> declared = new ArrayList<>();

            for (Field field : current.getDeclaredFields()) {
                int modifiers = field.getModifiers();

                if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()) continue;

                declared.add(field);
            }

            fields.addAll(0, declared);
        }

        return fields;
    }

    private static List<Field> append(List<Field> fields, Field field) {
        List<Field> appended = new ArrayList<>(fields);
        appended.add(field);

        return appended;
    }

    static @Nullable Object get(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not read " + field, e);
        }
    }

    static void set(Field field, Object owner, Object value) {
        try {
            field.set(owner, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not write " + field, e);
        }
    }

    private static IllegalArgumentException unsupported(String path, String reason) {
        return new IllegalArgumentException("The setting '" + path + "' is not supported: " + reason);
    }
}
