package com.macuguita.assembler_core.testmod.screen;

import java.util.List;

import com.macuguita.assembler_core.client.api.ImGuiScaling;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.KeyIcons;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.theme.ImGuiFont;
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.api.widget.ImGuiIcon;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.testmod.DemoItems;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import com.macuguita.imgui.type.ImBoolean;
import com.macuguita.imgui.type.ImFloat;
import com.macuguita.imgui.type.ImInt;
import com.macuguita.imgui.type.ImString;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The textured widgets of the Assembler look, next to Dear ImGui's own under both themes and one of the test mod's own.
 */
public final class LookDemoScreen extends ImGuiScreen {
    private static final float MARGIN = 8.0F;
    private static final float SETTINGS_WIDTH = 190.0F;
    private static final float DIALOG_WIDTH = 190.0F;
    private static final float ROW = 16.0F;
    private static final String QUESTION = "Delete the villager?";
    private static final List<String> MODES = List.of("Walking", "Standing", "Following the player");

    // Kinds the library does not have, which look the same way under any theme that leaves them alone
    private static final ImGuiButtonStyle SUCCESS = ImGuiButtonStyle.of(testmod("button_success"));
    private static final ImGuiIcon STAR = ImGuiIcon.of(testmod("icon_star"));
    private static final ImGuiPanel SLATE = ImGuiPanel.of(testmod("slate"), 0xE8EDF5, 0x2D3440);
    private static final List<ImGuiIcon> ICONS = List.of(ImGuiIcon.CLOSE, ImGuiIcon.LEFT, ImGuiIcon.RIGHT,
            ImGuiIcon.PLUS, ImGuiIcon.MINUS, ImGuiIcon.PEN, ImGuiIcon.UNDO, ImGuiIcon.REDO, STAR);

    // A theme as another mod would make one, with sprites of its own
    private static final ImGuiTheme PARCHMENT = ImGuiTheme.builder(ImGuiTheme.assembler())
            .color(ImGuiCol.Text, 0x3B2A1A)
            .color(ImGuiCol.WindowBg, 0xE8D8B0)
            .color(ImGuiCol.PopupBg, 0xE8D8B0)
            .color(ImGuiCol.Border, 0x3B2A1A)
            .color(ImGuiCol.TitleBg, 0xC9A04E)
            .color(ImGuiCol.TitleBgActive, 0xC9A04E)
            .color(ImGuiCol.FrameBg, 0xF7EDD2)
            .color(ImGuiCol.FrameBgHovered, 0xFFF8E4)
            .color(ImGuiCol.FrameBgActive, 0xCDB98C)
            .color(ImGuiCol.Button, 0xC9A04E)
            .color(ImGuiCol.ButtonHovered, 0xDDB865)
            .color(ImGuiCol.ButtonActive, 0xA8823A)
            .color(ImGuiCol.CheckMark, 0x3B2A1A)
            .color(ImGuiCol.ScrollbarBg, 0xCDB98C)
            .styleVar(ImGuiStyleVar.FrameRounding, 2.0F)
            .styleVar(ImGuiStyleVar.ItemSpacing, 4.0F, 4.0F)
            .panel(ImGuiPanel.LIGHT, parchment("panel"), 0x3B2A1A, 0xE8D8B0)
            .panel(ImGuiPanel.MENU, parchment("panel"), 0x3B2A1A, 0xE8D8B0)
            .button(ImGuiButtonStyle.NORMAL, parchment("button"), parchment("button_highlighted"),
                    parchment("button_disabled"))
            .buttonText(ImGuiButtonStyle.NORMAL, 0xF7EDD2, 0xC4B89C)
            .toggle(parchment("toggle_on"), parchment("toggle_off"))
            .textField(parchment("text_field"), parchment("text_field_focused"))
            .textFieldText(0x3B2A1A, 0x8A6A3A)
            .itemSlot(parchment("item_slot"))
            .button(ImGuiButtonStyle.ICON, parchment("button"), parchment("button_highlighted"),
                    parchment("button_disabled"))
            .buttonText(ImGuiButtonStyle.ICON, 0xF7EDD2, 0x4A4034)
            .clickSound(SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath("minecraft", "item.book.page_turn")))
            .icon(ImGuiIcon.CLOSE, parchment("icon_close"))
            .build();

    private final Screen parent;
    private @Nullable List<ItemStack> slots;
    private final ImBoolean sound = new ImBoolean(true);
    private final ImBoolean locked = new ImBoolean();
    private final ImString name = new ImString("Villager", 64);
    private final ImString search = new ImString(64);
    private final ImInt mode = new ImInt();
    private final float[] speed = {0.5F};
    private final ImFloat volume = new ImFloat(0.5F);
    private final ImInt count = new ImInt(4);
    private final ImString speech = new ImString("Thanks for your work!\nZażółć gęślą jaźń, 12345", 400);
    private final ImBoolean minecraftFont = new ImBoolean(true);
    private boolean parchment;
    private boolean editing;
    private String last = "Nothing clicked yet";

    public LookDemoScreen(Screen parent) {
        super(Component.translatable("screen.assembler_core_testmod.look"));
        this.parent = parent;
    }

    private static ResourceLocation testmod(String name) {
        return ResourceLocation.fromNamespaceAndPath("assembler_core_testmod", name);
    }

    private static ResourceLocation parchment(String name) {
        return testmod("parchment/" + name);
    }

    @Override
    public ImGuiTheme theme() {
        ImGuiTheme theme = parchment ? PARCHMENT : ImGuiTheme.assembler();

        return minecraftFont.get() ? theme.withFont(ImGuiFont.minecraft()) : theme;
    }

    @Override
    public void renderImGui() {
        float unit = ImGuiScaling.guiPixel();
        settings(unit);
        if (editing) {
            dialog(unit);
        } else {
            plain(unit);
            scrolling(unit);
        }
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }

    private void settings(float unit) {
        ImGui.setNextWindowPos(MARGIN * unit, MARGIN * unit, ImGuiCond.FirstUseEver);

        if (ImGuiPanel.LIGHT.begin("Look settings", ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGuiWidgets.title(Component.literal("Settings"));
            ImGui.setNextItemWidth(SETTINGS_WIDTH * unit);
            ImGuiWidgets.textField("name", name);
            ImGui.setNextItemWidth(SETTINGS_WIDTH * unit);
            ImGuiWidgets.textField("search", "Search...", search);
            ImGuiWidgets.toggle(Component.literal("Sound"), sound);
            ImGuiWidgets.toggle(Component.literal("Lock the buttons below"), locked);
            ImGuiWidgets.choice(Component.literal("Mode"), MODES, mode, Component::literal);
            ImGui.setNextItemWidth(SETTINGS_WIDTH * unit);
            ImGuiWidgets.slider(Component.literal("Volume"), volume, 0.0F, 1.0F, "%.2f");
            ImGui.setNextItemWidth(SETTINGS_WIDTH * unit);
            ImGuiWidgets.slider(Component.literal("Count"), count, 0, 16);

            if (ImGui.beginCombo("Combo", MODES.get(Math.floorMod(mode.get(), MODES.size())))) {
                for (int i = 0; i < MODES.size(); i++) {
                    if (ImGui.selectable(MODES.get(i), i == mode.get())) mode.set(i);
                }

                ImGui.endCombo();
            }

            dropdown(unit);
            slots();
            ImGui.beginDisabled(locked.get());
            buttons(unit);
            icons();
            ImGui.endDisabled();
            question();
            ImGuiWidgets.label(Component.literal(last));
        }

        ImGuiPanel.LIGHT.end();
    }

    private void dropdown(float unit) {
        ImGui.setNextItemWidth(SETTINGS_WIDTH * unit);

        if (!ImGuiWidgets.beginDropdown("dropdown", Component.literal(MODES.get(mode.get())))) return;

        for (int i = 0; i < MODES.size(); i++) {
            if (ImGuiWidgets.dropdownOption(Component.literal(MODES.get(i)))) mode.set(i);
        }

        ImGuiWidgets.endDropdown();
    }

    private void slots() {
        List<ItemStack> displayed;

        if (!DemoItems.areComponentsBound()) {
            displayed = List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
        } else {
            if (slots == null) {
                slots = List.of(DemoItems.stack(Items.EMERALD, 12),
                        DemoItems.stack(Items.DIAMOND_PICKAXE), DemoItems.stack(Items.BREAD, 3), ItemStack.EMPTY);
            }

            displayed = slots;
        }

        for (int i = 0; i < displayed.size(); i++) {
            if (i > 0) ImGui.sameLine();

            if (ImGuiWidgets.itemSlot("slot" + i, displayed.get(i))) last = "Clicked slot " + (i + 1);
        }
    }

    private void buttons(float unit) {
        float third = (SETTINGS_WIDTH - 8.0F) / 3.0F * unit;

        if (ImGuiButton.of(Component.translatable("gui.back")).withSize(third, ROW * unit).submit()) onClose();

        ImGui.sameLine();

        if (ImGuiButton.of(Component.literal("Save"))
                .withStyle(ImGuiButtonStyle.PRIMARY)
                .withSize(third, ROW * unit)
                .submit()) {
            last = "Saved";
        }

        ImGui.sameLine();

        if (ImGuiButton.of(Component.literal("Delete"))
                .withStyle(ImGuiButtonStyle.DANGER)
                .withSize(third, ROW * unit)
                .submit()) {
            ImGui.openPopup(QUESTION);
        }

        ImGuiButton.of(Component.literal("A label far too long for its button, so it scrolls"))
                .withIcon(ImGuiIcon.PEN.sprite())
                .withSize(SETTINGS_WIDTH * unit, 20.0F * unit)
                .submit();
    }

    private void question() {
        if (!ImGuiPanel.MENU.beginModal(QUESTION)) return;

        ImGuiWidgets.label(Component.literal(QUESTION));

        if (ImGuiButton.of(Component.literal("Delete it")).withStyle(ImGuiButtonStyle.DANGER).submit()) {
            last = "Deleted";
            ImGui.closeCurrentPopup();
        }

        ImGui.sameLine();

        if (ImGuiButton.of(Component.translatable("gui.cancel")).submit()) ImGui.closeCurrentPopup();

        ImGuiPanel.MENU.endModal();
    }

    private void keyHints() {
        Options options = Minecraft.getInstance().options;
        List<Component> hints = List.of(
                Component.empty().append("Press ").append(KeyIcons.of(options.keyInventory)).append(" for items"),
                Component.empty().append(KeyIcons.control()).append(KeyIcons.of("S")).append(" saves, ")
                        .append(KeyIcons.alt()).append(KeyIcons.of(options.keyShift)),
                Component.empty().append(KeyIcons.mouseLeft()).append(KeyIcons.mouseRight())
                        .append(KeyIcons.mouseMiddle()).append(KeyIcons.mouseDrag()).append(KeyIcons.scroll())
                        .append(KeyIcons.command()).append(KeyIcons.option()),
                // Narrow and wide labels, and styles around them, which the keys must not take
                Component.empty().append(KeyIcons.of("I")).append(KeyIcons.of("W")).append(KeyIcons.of("1"))
                        .append(KeyIcons.of("←")).append(KeyIcons.of("F12")).append(KeyIcons.of("Space"))
                        .withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC));

        for (Component hint : hints) {
            ImGuiText.of(hint).withShadow().submit();
        }
    }

    private void icons() {
        for (int i = 0; i < ICONS.size(); i++) {
            ImGuiIcon icon = ICONS.get(i);
            String name = icon.sprite().getPath();

            if (i > 0) ImGui.sameLine();

            if (ImGuiWidgets.iconButton(icon, Component.literal(name))) {
                // The pen swaps the other windows for a panel like an editor's
                if (icon.equals(ImGuiIcon.PEN)) editing = true;

                last = "Clicked " + name;
            }
        }

        if (ImGuiButton.of(Component.literal("A style of the test mod's own")).withStyle(SUCCESS).filled().submit()) {
            last = "Succeeded";
        }
    }

    private void plain(float unit) {
        float x = (SETTINGS_WIDTH + 4.0F * MARGIN) * unit;
        ImGui.setNextWindowPos(x, MARGIN * unit, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Dear ImGui's widgets", ImGuiWindowFlags.AlwaysAutoResize)) {
            if (ImGui.checkbox("Minecraft's font", minecraftFont.get())) minecraftFont.set(!minecraftFont.get());

            if (ImGui.checkbox("A theme of the test mod's own", parchment)) parchment = !parchment;

            samples();

            // Its white text would not show on the parchment window
            if (!parchment) conventional();
        }

        ImGui.end();
    }

    private void conventional() {
        ImGui.separator();
        ImGuiTheme theme = ImGuiTheme.dearImGui();
        theme.push();
        ImGui.text("The same under its conventional theme");
        ImGui.pushID("plain");
        samples();
        ImGui.popID();
        theme.pop();
    }

    private void samples() {
        ImGui.button("Button");
        ImGui.sameLine();

        if (ImGui.checkbox("Checkbox", sound.get())) sound.set(!sound.get());

        ImGui.sliderFloat("Speed", speed, 0.0F, 1.0F);
        ImGui.inputText("Name", name);
    }

    // A panel too short for its contents, to show the scrollbar over the texture
    private void scrolling(float unit) {
        float x = (SETTINGS_WIDTH + 4.0F * MARGIN) * unit;
        float y = ImGui.getIO().getDisplaySizeY() - 80.0F * unit;
        ImGui.setNextWindowPos(x, y, ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSize(140.0F * unit, 72.0F * unit, ImGuiCond.FirstUseEver);

        if (SLATE.begin("Look list", 0)) {
            keyHints();
            for (int i = 1; i <= 20; i++) {
                ImGuiWidgets.label(Component.literal("Line number " + i));
            }
        }

        SLATE.end();
    }

    // Built like a settings panel of an editor
    private void dialog(float unit) {
        float x = (SETTINGS_WIDTH + 4.0F * MARGIN) * unit;
        ImGui.setNextWindowPos(x, MARGIN * unit, ImGuiCond.Appearing);

        if (ImGuiPanel.LIGHT.begin("Look editor", ImGuiWindowFlags.AlwaysAutoResize)) {
            float left = ImGui.getCursorPosX();
            float top = ImGui.getCursorPosY();
            ImGuiWidgets.title(Component.literal("DIALOG"));
            float below = ImGui.getCursorPosY();
            ImGui.setCursorPos(left + (DIALOG_WIDTH - 16.0F) * unit, top);

            if (ImGuiWidgets.iconButton(ImGuiIcon.CLOSE, Component.translatable("gui.back"))) editing = false;

            ImGui.setCursorPos(left, Math.max(below, ImGui.getCursorPosY()));
            ImGui.dummy(DIALOG_WIDTH * unit, 0.0F);
            ImGuiWidgets.section(Component.literal("Speech"));
            ImGuiWidgets.textArea("speech", speech, DIALOG_WIDTH * unit, 60.0F * unit);
            ImGuiWidgets.section(Component.literal("Answers"));
            ImGuiWidgets.label(Component.literal("None: the player just continues."));
            ImGuiWidgets.separator();
            ImGuiButton.of(Component.literal("+ Add answer"))
                    .withStyle(ImGuiButtonStyle.PRIMARY)
                    .withSize(DIALOG_WIDTH * unit, 20.0F * unit)
                    .submit();
        }

        ImGuiPanel.LIGHT.end();
    }
}
