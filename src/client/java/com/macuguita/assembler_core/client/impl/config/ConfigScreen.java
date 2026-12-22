package com.macuguita.assembler_core.client.impl.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.picker.ImGuiPickerScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.api.widget.ImGuiIcon;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.impl.config.ConfigCategory;
import com.macuguita.assembler_core.impl.config.ConfigFileImpl;
import com.macuguita.assembler_core.impl.config.ConfigNode;
import com.macuguita.assembler_core.impl.config.ConfigOption;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiTableColumnFlags;
import com.macuguita.imgui.flag.ImGuiTableFlags;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImBoolean;
import com.macuguita.imgui.type.ImString;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The screen editing the configs of a mod: a tab for each file, a search field and a foldable heading for each
 * category. Nothing changes until it is confirmed.
 */
public final class ConfigScreen extends ImGuiScreen implements ImGuiPickerScreen.Backdrop {
    // In GUI units
    private static final float WIDTH = 360.0F;
    private static final float MARGIN = 12.0F;
    private static final float PADDING = 8.0F;
    private static final float SPACING = 4.0F;
    private static final float EDITOR_WIDTH = 150.0F;
    private static final float ICON_SIZE = 16.0F;
    private static final float BUTTON_HEIGHT = 18.0F;
    private static final float INDENT = 8.0F;
    private static final float TEXT_OFFSET = 4.0F;

    private final @Nullable Screen parent;
    private final String modId;
    private final List<ConfigDraft> drafts = new ArrayList<>();
    private final ImString search = new ImString(128);
    private final Map<String, ImBoolean> folds = new HashMap<>();
    private final ConfigValueEditor editor;
    private int tab;
    private @Nullable Runnable pending;

    public ConfigScreen(@Nullable Screen parent, String modId, List<ConfigFileImpl<?>> files) {
        super(Component.translatable("assembler_core.config.title", ConfigNames.mod(modId)));
        this.parent = parent;
        this.modId = modId;
        this.editor = new ConfigValueEditor(this, this::open);

        for (ConfigFileImpl<?> file : files) {
            drafts.add(new ConfigDraft(file));
        }
    }

    @Override
    public ImGuiTheme theme() {
        return ImGuiPickerScreen.DEFAULT_THEME;
    }

    @Override
    public void renderImGui() {
        submitWindow(ImGuiWindowFlags.None);

        if (pending != null) {
            Runnable action = pending;
            pending = null;
            action.run();
        }
    }

    // Behind a picker, which should be the only thing that takes input
    @Override
    public void renderImGuiBackdrop() {
        submitWindow(ImGuiWindowFlags.NoInputs);
        pending = null;
    }

    private void submitWindow(int inputFlags) {
        float unit = ImGuiScaling.guiPixel();
        float displayWidth = ImGui.getIO().getDisplaySizeX();
        float displayHeight = ImGui.getIO().getDisplaySizeY();
        float width = Math.min(WIDTH * unit, displayWidth - 2.0F * MARGIN * unit);
        float height = displayHeight - 2.0F * MARGIN * unit;
        ImGui.setNextWindowPos(displayWidth / 2.0F, displayHeight / 2.0F, ImGuiCond.Always, 0.5F, 0.5F);
        ImGui.setNextWindowSize(width, height);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, PADDING * unit, PADDING * unit);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, SPACING * unit, SPACING * unit);
        int flags = ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoResize | ImGuiWindowFlags.NoScrollbar
                | ImGuiWindowFlags.NoScrollWithMouse | ImGuiWindowFlags.NoSavedSettings | inputFlags;

        if (ImGuiPanel.LIGHT.begin("##assembler_config", flags)) {
            header();
            float footer = BUTTON_HEIGHT * unit + ImGui.getStyle().getItemSpacingY();
            ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);

            if (ImGui.beginChild("##settings_" + tab, 0.0F, -footer, false, inputFlags)) {
                category(current().file().schema(), query());
            }

            ImGui.endChild();
            ImGui.popStyleColor();
            footer(unit);
        }

        ImGuiPanel.LIGHT.end();
        ImGui.popStyleVar(2);
    }

    private ConfigDraft current() {
        return drafts.get(tab);
    }

    private void header() {
        ImGuiWidgets.title(title, ImGui.getContentRegionAvailX());

        if (drafts.size() > 1) tabs();

        ImGui.setNextItemWidth(-1.0F);
        ImGuiWidgets.textField("config_search", Component.translatable("assembler_core.picker.search").getString(),
                search);
    }

    private void tabs() {
        float spacing = ImGui.getStyle().getItemSpacingX();
        float width = (ImGui.getContentRegionAvailX() - spacing * (drafts.size() - 1)) / drafts.size();

        for (int i = 0; i < drafts.size(); i++) {
            String name = drafts.get(i).file().name();
            Component label = name.isEmpty()
                    ? ConfigNames.translated("config." + modId + ".title", "general")
                    : ConfigNames.translated(drafts.get(i).keyPrefix() + ".title", name);

            if (i == tab) label = label.copy().withStyle(ChatFormatting.UNDERLINE);
            if (i > 0) ImGui.sameLine();

            if (ImGuiButton.of(label)
                    .withId("config_tab_" + i)
                    .withSize(width, BUTTON_HEIGHT * ImGuiScaling.guiPixel())
                    .submit() && i != tab) {
                tab = i;
                editor.forget();
            }
        }
    }

    private String query() {
        return search.get().strip().toLowerCase(Locale.ROOT);
    }

    private boolean matches(ConfigNode node, String query) {
        if (query.isEmpty() || node.path().toLowerCase(Locale.ROOT).contains(query)
                || ConfigNames.name(current().keyPrefix(), node).getString().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }

        return node instanceof ConfigCategory category
                && category.children().stream().anyMatch(child -> matches(child, query));
    }

    // Settings are collected into one table until a category interrupts them
    private void category(ConfigCategory category, String query) {
        float unit = ImGuiScaling.guiPixel();
        List<ConfigOption> options = new ArrayList<>();

        for (ConfigNode node : category.children()) {
            if (!matches(node, query)) continue;

            if (node instanceof ConfigOption option) {
                options.add(option);
            } else if (node instanceof ConfigCategory child) {
                table(options);
                options.clear();
                ImBoolean open = folds.computeIfAbsent(tab + ":" + child.path(), key -> new ImBoolean(true));
                boolean shown = ImGuiWidgets.section(ConfigNames.name(current().keyPrefix(), child), open);
                List<Component> description = ConfigNames.description(current().keyPrefix(), child);

                if (!description.isEmpty() && ImGui.isItemHovered()) ImGuiWidgets.tooltip(description);

                // A search shows what it found, folded or not
                if (shown || !query.isEmpty()) {
                    ImGui.indent(INDENT * unit);
                    // A category found by its own name shows everything in it
                    category(child, matchesName(child, query) ? "" : query);
                    ImGui.unindent(INDENT * unit);
                }
            }
        }

        table(options);
    }

    private boolean matchesName(ConfigNode node, String query) {
        return node.path().toLowerCase(Locale.ROOT).contains(query)
                || ConfigNames.name(current().keyPrefix(), node).getString().toLowerCase(Locale.ROOT).contains(query);
    }

    private void table(List<ConfigOption> options) {
        if (options.isEmpty()) return;

        float unit = ImGuiScaling.guiPixel();
        float editorWidth = Math.min(EDITOR_WIDTH * unit, ImGui.getContentRegionAvailX() / 2.0F);

        if (!ImGui.beginTable("##options_" + options.get(0).path(), 3, ImGuiTableFlags.None)) return;

        ImGui.tableSetupColumn("name", ImGuiTableColumnFlags.WidthStretch);
        ImGui.tableSetupColumn("value", ImGuiTableColumnFlags.WidthFixed, editorWidth);
        ImGui.tableSetupColumn("action", ImGuiTableColumnFlags.WidthFixed, ICON_SIZE * unit);

        for (ConfigOption option : options) {
            ImGui.pushID(option.path());

            if (option.isList()) {
                list(option);
            } else {
                single(option);
            }

            ImGui.popID();
        }

        ImGui.endTable();
    }

    private void single(ConfigOption option) {
        ConfigDraft draft = current();
        Object value = draft.get(option);

        ImGui.tableNextRow();
        ImGui.tableNextColumn();
        label(option);
        ImGui.tableNextColumn();
        editor.submit(tab + ":" + option.path(), draft.keyPrefix(), option, value, changed -> draft.set(option, changed));
        ImGui.tableNextColumn();
        resetButton(option);
    }

    // A row with the name, then one for each element and one to add another
    private void list(ConfigOption option) {
        ConfigDraft draft = current();
        List<?> values = (List<?>) draft.get(option);

        ImGui.tableNextRow();
        ImGui.tableNextColumn();
        label(option);
        ImGui.tableNextColumn();

        if (ImGuiWidgets.iconButton(ImGuiIcon.PLUS, Component.translatable("assembler_core.config.add"))) {
            append(option, newElement(option));
        }

        ImGui.tableNextColumn();
        resetButton(option);

        for (int i = 0; i < values.size(); i++) {
            int index = i;
            ImGui.pushID(i);
            ImGui.tableNextRow();
            ImGui.tableSetColumnIndex(1);
            editor.submit(tab + ":" + option.path() + "[" + i + "]", draft.keyPrefix(), option, values.get(i),
                    changed -> replace(option, index, changed));
            ImGui.tableSetColumnIndex(2);

            if (ImGuiWidgets.iconButton(ImGuiIcon.MINUS, Component.translatable("assembler_core.config.remove"))) {
                later(() -> remove(option, index));
            }

            ImGui.popID();
        }
    }

    private void append(ConfigOption option, Object element) {
        List<Object> values = new ArrayList<>((List<?>) current().get(option));
        values.add(element);
        current().set(option, values);
    }

    private void replace(ConfigOption option, int index, Object element) {
        List<Object> values = new ArrayList<>((List<?>) current().get(option));

        if (index >= values.size()) return;

        values.set(index, element);
        current().set(option, values);
    }

    private void remove(ConfigOption option, int index) {
        List<Object> values = new ArrayList<>((List<?>) current().get(option));

        if (index >= values.size()) return;

        values.remove(index);
        current().set(option, values);
        editor.forget();
    }

    private static Object newElement(ConfigOption option) {
        return switch (option.type()) {
            case BOOLEAN -> false;
            case INTEGER -> (int) smallest(option);
            case LONG -> (long) smallest(option);
            case FLOAT -> (float) smallest(option);
            case DOUBLE -> smallest(option);
            case STRING -> "";
            case ENUM -> option.constants().get(0);
            case COLOR -> 0xFFFFFF;
        };
    }

    // Zero, or the value of the range closest to it
    private static double smallest(ConfigOption option) {
        return option.range() == null ? 0.0 : Math.max(option.range().min(), Math.min(option.range().max(), 0.0));
    }

    private void label(ConfigOption option) {
        Component name = ConfigNames.name(current().keyPrefix(), option);
        ImGui.setCursorPosY(ImGui.getCursorPosY() + TEXT_OFFSET * ImGuiScaling.guiPixel());
        ImGuiText text = ImGuiText.of(name).withColor(textColor());
        float space = ImGui.getContentRegionAvailX();

        if (space > 0.0F && text.width() > space) text = text.scrolling(space);

        text.submit();

        if (!ImGui.isItemHovered()) return;

        List<Component> lines = new ArrayList<>(ConfigNames.description(current().keyPrefix(), option));

        if (option.restartRequired()) {
            lines.add(Component.translatable("assembler_core.config.restart").withStyle(ChatFormatting.GOLD));
        }

        if (!lines.isEmpty()) ImGuiWidgets.tooltip(lines);
    }

    private void resetButton(ConfigOption option) {
        boolean changed = !current().get(option).equals(option.defaultValue());

        if (!changed) ImGui.beginDisabled();

        if (ImGuiWidgets.iconButton(ImGuiIcon.UNDO, Component.translatable("assembler_core.config.reset"))) {
            current().set(option, option.defaultValue());
            editor.forget();
        }

        if (!changed) ImGui.endDisabled();
    }

    private void footer(float unit) {
        float spacing = ImGui.getStyle().getItemSpacingX();
        float width = (ImGui.getContentRegionAvailX() - 2.0F * spacing) / 3.0F;
        float height = BUTTON_HEIGHT * unit;

        if (ImGuiButton.of(Component.translatable("assembler_core.config.defaults"))
                .withSize(width, height)
                .submit()) {
            current().reset();
            editor.forget();
        }

        if (drafts.stream().anyMatch(ConfigDraft::needsRestart) && ImGui.isItemHovered()) {
            ImGuiWidgets.tooltip(Component.translatable("assembler_core.config.restart"));
        }

        ImGui.sameLine();

        if (ImGuiButton.of(Component.translatable("gui.cancel")).withSize(width, height).submit()) {
            later(this::onClose);
        }

        ImGui.sameLine();

        if (ImGuiButton.of(Component.translatable("gui.done"))
                .withStyle(ImGuiButtonStyle.NORMAL)
                .withSize(width, height)
                .submit()) {
            later(() -> {
                drafts.forEach(ConfigDraft::apply);
                onClose();
            });
        }
    }

    private static int textColor() {
        int packed = ImGui.getColorU32(ImGuiCol.Text);

        return (packed & 0xFF) << 16 | (packed & 0xFF00) | (packed >> 16 & 0xFF);
    }

    private void later(Runnable action) {
        this.pending = action;
    }

    private void open(Screen screen) {
        later(() -> {
            if (minecraft != null) minecraft.setScreen(screen);
        });
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }
}
