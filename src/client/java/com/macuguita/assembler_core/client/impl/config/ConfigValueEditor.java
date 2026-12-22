package com.macuguita.assembler_core.client.impl.config;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import com.macuguita.assembler_core.api.config.ConfigPicker;
import com.macuguita.assembler_core.api.config.ConfigRange;
import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.picker.ColorPickerScreen;
import com.macuguita.assembler_core.client.api.picker.ItemPickerScreen;
import com.macuguita.assembler_core.client.api.picker.ParticlePickerScreen;
import com.macuguita.assembler_core.client.api.picker.SoundPickerScreen;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.impl.config.ConfigOption;
import com.macuguita.assembler_core.impl.config.ValueType;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.type.ImBoolean;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/**
 * Submits the widget editing one value, filling the width that is left. Changes, including those made later by a picker
 * screen, are handed to a setter.
 */
final class ConfigValueEditor {
    private static final int TEXT_LENGTH = 4096;
    private static final int NUMBER_LENGTH = 32;
    private static final float FIELD_HEIGHT = 16.0F;
    private static final float PICK_WIDTH = 20.0F;
    private static final int ERROR_COLOR = 0xFF2020C0;

    private final Screen screen;
    // Picker screens are opened once the frame is over
    private final Consumer<Screen> opener;
    private final Map<String, ImString> texts = new HashMap<>();
    // The value each text was last made from, to notice changes made by other means
    private final Map<String, Object> textSources = new HashMap<>();

    ConfigValueEditor(Screen screen, Consumer<Screen> opener) {
        this.screen = screen;
        this.opener = opener;
    }

    void submit(String id, String keyPrefix, ConfigOption option, Object value, Consumer<Object> setter) {
        switch (option.type()) {
            case BOOLEAN -> {
                ImBoolean state = new ImBoolean((Boolean) value);

                if (ImGuiWidgets.toggle(Component.empty(), state)) setter.accept(state.get());
            }
            case ENUM -> choice(id, keyPrefix, option, (Enum<?>) value, setter);
            case COLOR -> color(id, (Integer) value, setter);
            case STRING -> text(id, option, (String) value, setter);
            case INTEGER, LONG, FLOAT, DOUBLE -> number(id, option, (Number) value, setter);
        }
    }

    private static void choice(String id, String keyPrefix, ConfigOption option, Enum<?> value, Consumer<Object> setter) {
        ImGui.setNextItemWidth(-1.0F);

        if (!ImGuiWidgets.beginDropdown(id, constantName(keyPrefix, option, value))) return;

        for (Enum<?> constant : option.constants()) {
            if (ImGuiWidgets.dropdownOption(constantName(keyPrefix, option, constant))) setter.accept(constant);
        }

        ImGuiWidgets.endDropdown();
    }

    private static Component constantName(String keyPrefix, ConfigOption option, Enum<?> constant) {
        String key = keyPrefix + "." + option.path() + "." + constant.name().toLowerCase(Locale.ROOT);

        return ConfigNames.translated(key, constant.name());
    }

    private void color(String id, int value, Consumer<Object> setter) {
        float unit = ImGuiScaling.guiPixel();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float width = ImGui.getContentRegionAvailX();
        float height = FIELD_HEIGHT * unit;

        if (ImGui.invisibleButton("##" + id, width, height)) {
            opener.accept(new ColorPickerScreen(screen, value, setter::accept));
        }

        // ImGui packs colors as 0xAABBGGRR
        int packed = 0xFF000000 | (value & 0xFF) << 16 | (value & 0xFF00) | (value >> 16 & 0xFF);
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.addRectFilled(x, y, x + width, y + height, ImGui.getColorU32(ImGuiCol.Text));
        drawList.addRectFilled(x + unit, y + unit, x + width - unit, y + height - unit, packed);

        if (ImGui.isItemHovered()) {
            ImGuiWidgets.tooltip(Component.literal(String.format(Locale.ROOT, "#%06X", value & 0xFFFFFF)));
        }
    }

    private void text(String id, ConfigOption option, String value, Consumer<Object> setter) {
        ImString buffer = buffer(id, value, value, TEXT_LENGTH);
        ConfigPicker.Type picker = option.picker();
        float pickWidth = PICK_WIDTH * ImGuiScaling.guiPixel();
        float spacing = ImGui.getStyle().getItemSpacingX();
        ImGui.setNextItemWidth(picker == null ? -1.0F : ImGui.getContentRegionAvailX() - pickWidth - spacing);

        if (ImGuiWidgets.textField(id, buffer)) {
            textSources.put(id, buffer.get());
            setter.accept(buffer.get());
        }

        if (picker == null) return;

        ImGui.sameLine();

        if (ImGuiButton.of(Component.literal("..."))
                .withId(id + "_pick")
                .withSize(pickWidth, FIELD_HEIGHT * ImGuiScaling.guiPixel())
                .submit()) {
            opener.accept(picker(picker, setter));
        }
    }

    private Screen picker(ConfigPicker.Type type, Consumer<Object> setter) {
        return switch (type) {
            case SOUND -> new SoundPickerScreen(screen, picked -> setter.accept(picked.toString()));
            case PARTICLE -> new ParticlePickerScreen(screen, picked -> setter.accept(picked.toString()));
            case ITEM -> ItemPickerScreen.items(screen,
                    pick -> setter.accept(BuiltInRegistries.ITEM.getKey(pick.stack().getItem()).toString()));
            case BLOCK -> ItemPickerScreen.blocks(screen, pick -> {
                Block block = pick.block();

                if (block == null && pick.stack().getItem() instanceof BlockItem item) block = item.getBlock();

                if (block != null) setter.accept(BuiltInRegistries.BLOCK.getKey(block).toString());
            });
        };
    }

    // A slider where there is a range to slide over, else a text field
    private void number(String id, ConfigOption option, Number value, Consumer<Object> setter) {
        ConfigRange range = option.range();

        if (range != null && slider(id, option.type(), range, value, setter)) return;

        ImString buffer = buffer(id, value, value.toString(), NUMBER_LENGTH);
        boolean invalid = parse(option, buffer.get()).isEmpty();
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        float width = ImGui.getContentRegionAvailX();
        ImGui.setNextItemWidth(-1.0F);

        if (ImGuiWidgets.textField(id, buffer)) {
            parse(option, buffer.get()).ifPresent(number -> {
                textSources.put(id, number);
                setter.accept(number);
            });
        }

        if (!invalid) return;

        float unit = ImGuiScaling.guiPixel();
        ImGui.getWindowDrawList()
                .addRectFilled(x, y + FIELD_HEIGHT * unit, x + width, y + (FIELD_HEIGHT + 1.0F) * unit, ERROR_COLOR);
    }

    private static boolean slider(String id, ValueType type, ConfigRange range, Number value,
            Consumer<Object> setter) {
        ImGui.setNextItemWidth(-1.0F);

        if (type == ValueType.FLOAT || type == ValueType.DOUBLE) {
            float[] state = {value.floatValue()};

            if (ImGui.sliderFloat("##" + id, state, (float) range.min(), (float) range.max())) {
                float clamped = (float) Math.max(range.min(), Math.min(range.max(), state[0]));

                if (type == ValueType.FLOAT) {
                    setter.accept(clamped);
                } else {
                    setter.accept(Double.parseDouble(Float.toString(clamped)));
                }
            }

            return true;
        }

        // Dear ImGui's integer sliders only go this far
        if (range.min() < Integer.MIN_VALUE / 2 || range.max() > Integer.MAX_VALUE / 2) return false;

        int[] state = {value.intValue()};
        int min = (int) Math.ceil(range.min());
        int max = (int) Math.floor(range.max());

        if (ImGui.sliderInt("##" + id, state, min, max)) {
            int clamped = Math.max(min, Math.min(max, state[0]));

            if (type == ValueType.LONG) {
                setter.accept((long) clamped);
            } else {
                setter.accept(clamped);
            }
        }

        return true;
    }

    private static Optional<Object> parse(ConfigOption option, String text) {
        try {
            Number number = switch (option.type()) {
                case INTEGER -> Integer.valueOf(text.strip());
                case LONG -> Long.valueOf(text.strip());
                case FLOAT -> Float.valueOf(text.strip());
                default -> Double.valueOf(text.strip());
            };
            ConfigRange range = option.range();

            if (range != null && !(number.doubleValue() >= range.min() && number.doubleValue() <= range.max())) {
                return Optional.empty();
            }

            return Optional.of(number);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private ImString buffer(String id, Object source, String text, int length) {
        ImString buffer = texts.computeIfAbsent(id, key -> new ImString(Math.max(length, text.length() * 4 + 1)));

        if (!source.equals(textSources.get(id))) {
            textSources.put(id, source);
            buffer.set(text);
        }

        return buffer;
    }

    /** Forgets typed text, for when the values it belonged to moved. */
    void forget() {
        texts.clear();
        textSources.clear();
    }
}
