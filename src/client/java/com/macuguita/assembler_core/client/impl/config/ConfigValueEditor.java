package com.macuguita.assembler_core.client.impl.config;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import com.macuguita.assembler_core.api.config.ConfigPicker;
import com.macuguita.assembler_core.api.config.ConfigRange;
import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.picker.BlockIcons;
import com.macuguita.assembler_core.client.api.picker.ColorPickerScreen;
import com.macuguita.assembler_core.client.api.picker.ItemPickerScreen;
import com.macuguita.assembler_core.client.api.picker.ParticlePickerScreen;
import com.macuguita.assembler_core.client.api.picker.SoundPickerScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.assembler_core.client.impl.widget.FlatIconButtons;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.assembler_core.impl.config.ConfigOption;
import com.macuguita.assembler_core.impl.config.ValueType;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.type.ImBoolean;
import com.macuguita.imgui.type.ImFloat;
import com.macuguita.imgui.type.ImInt;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    // Around the color and the previews of blocks, items and particles, with a border of one pixel
    private static final ResourceLocation FRAME = Skin.sprite("config_frame");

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
        drawList.addRectFilled(x + unit, y + unit, x + width - unit, y + height - unit, packed);
        frame(drawList, x, y, width, height);

        if (ImGui.isItemHovered()) {
            ImGuiWidgets.tooltip(Component.literal(String.format(Locale.ROOT, "#%06X", value & 0xFFFFFF)));
        }
    }

    private void text(String id, ConfigOption option, String value, Consumer<Object> setter) {
        ImString buffer = buffer(id, value, value, TEXT_LENGTH);
        ConfigPicker.Type picker = option.picker();

        // Clicking the picture of a block, item or particle opens its picker like the button does
        if (picker != null) {
            if (preview(id, picker, value)) opener.accept(picker(picker, setter));

            ImGui.sameLine();
        }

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

    // Before the field: a button playing the sound, or what the block, item or particle looks like. Tells whether that
    // picture was clicked
    private static boolean preview(String id, ConfigPicker.Type type, String value) {
        float size = FIELD_HEIGHT * ImGuiScaling.guiPixel();
        ResourceLocation key = ResourceLocation.tryParse(value.strip());

        if (type == ConfigPicker.Type.SOUND) {
            if (FlatIconButtons.submitSilent(id + "_play", "config_play",
                    Component.translatable("assembler_core.sound_picker.play"), size) && key != null) {
                SoundPickerScreen.preview(key, 1.0F, 1.0F);
            }

            return false;
        }

        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton(id + "_preview", size, size);

        if (!ImGui.isItemVisible()) return clicked;

        ImDrawList drawList = ImGui.getWindowDrawList();
        frame(drawList, x, y, size, size);

        if (key == null) return clicked;

        // At full size over the frame's outline, so the pixels of 16 or 8 pixel pictures stay whole
        ItemStack stack = switch (type) {
            case ITEM -> BuiltInRegistries.ITEM.getOptional(key).map(ConfigValueEditor::itemStack)
                    .orElse(ItemStack.EMPTY);
            case BLOCK -> BuiltInRegistries.BLOCK.getOptional(key).map(BlockIcons::icon).orElse(ItemStack.EMPTY);
            default -> ItemStack.EMPTY;
        };

        if (type == ConfigPicker.Type.PARTICLE) {
            ParticlePickerScreen.drawParticle(drawList, key, x, y, size);
        } else if (!stack.isEmpty() && !stack.is(Items.AIR)) {
            ImGuiItems.draw(drawList, stack, x, y, size);

            if (ImGui.isItemHovered()) ImGuiItems.tooltip(stack);
        }

        return clicked;
    }

    private static ItemStack itemStack(Item item) {
        //? if >=26.1 {
        /*if (!BuiltInRegistries.ITEM.wrapAsHolder(item).areComponentsBound()) return ItemStack.EMPTY;
        *///?}

        return new ItemStack(item);
    }

    private static void frame(ImDrawList drawList, float x, float y, float width, float height) {
        ImGuiSprite.of(ThemeLook.sprite(FRAME)).draw(drawList, x, y, width, height);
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
            ImFloat state = new ImFloat(value.floatValue());

            if (ImGuiWidgets.slider(id, state, (float) range.min(), (float) range.max(), "%.3f")) {
                float clamped = (float) Math.max(range.min(), Math.min(range.max(), state.get()));

                if (type == ValueType.FLOAT) {
                    setter.accept(clamped);
                } else {
                    setter.accept(Double.parseDouble(Float.toString(clamped)));
                }
            }

            return true;
        }

        // Integer sliders only go this far
        if (range.min() < Integer.MIN_VALUE / 2 || range.max() > Integer.MAX_VALUE / 2) return false;

        ImInt state = new ImInt(value.intValue());
        int min = (int) Math.ceil(range.min());
        int max = (int) Math.floor(range.max());

        if (ImGuiWidgets.slider(id, state, min, max)) {
            int clamped = Math.max(min, Math.min(max, state.get()));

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
