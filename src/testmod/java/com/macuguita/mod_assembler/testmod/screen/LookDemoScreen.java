package com.macuguita.mod_assembler.testmod.screen;

import java.util.List;

import com.macuguita.mod_assembler.client.api.ImGuiScaling;
import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.api.theme.ImGuiFont;
import com.macuguita.mod_assembler.client.api.theme.ImGuiTheme;
import com.macuguita.mod_assembler.client.api.widget.ImGuiButton;
import com.macuguita.mod_assembler.client.api.widget.ImGuiButtonStyle;
import com.macuguita.mod_assembler.client.api.widget.ImGuiIcon;
import com.macuguita.mod_assembler.client.api.widget.ImGuiPanel;
import com.macuguita.mod_assembler.client.api.widget.ImGuiWidgets;
import com.macuguita.mod_assembler.testmod.DemoItems;
import com.macuguita.mod_assembler.testmod.Screens;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;
import imgui.type.ImInt;
import imgui.type.ImString;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The textured widgets of the Assembler look, next to Dear ImGui's own under both themes.
 */
public final class LookDemoScreen extends ImGuiScreen {
    private static final float MARGIN = 8.0F;
    private static final float SETTINGS_WIDTH = 190.0F;
    private static final float DIALOG_WIDTH = 190.0F;
    private static final float ROW = 16.0F;
    private static final String QUESTION = "Delete the villager?";
    private static final List<String> MODES = List.of("Walking", "Standing", "Following the player");

    private final Screen parent;
    private @Nullable List<ItemStack> slots;
    private final ImBoolean sound = new ImBoolean(true);
    private final ImBoolean locked = new ImBoolean();
    private final ImString name = new ImString("Villager", 64);
    private final ImString search = new ImString(64);
    private final ImInt mode = new ImInt();
    private final float[] speed = {0.5F};
    private final ImString speech = new ImString("Thanks for your work!\nZaż\u00f3łć gęślą jaźń, 12345", 400);
    private final ImBoolean minecraftFont = new ImBoolean(true);
    private boolean editing;
    private String last = "Nothing clicked yet";

    public LookDemoScreen(Screen parent) {
        super(Component.translatable("screen.mod_assembler_testmod.look"));
        this.parent = parent;
    }

    @Override
    public ImGuiTheme theme() {
        ImGuiTheme theme = ImGuiTheme.assembler();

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

            if (ImGui.beginCombo("Combo", MODES.get(Math.floorMod(mode.get(), MODES.size())))) {
                for (int i = 0; i < MODES.size(); i++) {
                    if (ImGui.selectable(MODES.get(i), i == mode.get())) mode.set(i);
                }

                ImGui.endCombo();
            }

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
                .withStyle(ImGuiButtonStyle.BLUE)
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

    private void icons() {
        for (ImGuiIcon icon : ImGuiIcon.values()) {
            if (icon.ordinal() > 0) ImGui.sameLine();

            if (ImGuiWidgets.iconButton(icon, Component.literal(icon.name()))) {
                // The pen swaps the other windows for a panel like an editor's
                if (icon == ImGuiIcon.PEN) editing = true;

                last = "Clicked " + icon.name();
            }
        }
    }

    private void plain(float unit) {
        float x = (SETTINGS_WIDTH + 4.0F * MARGIN) * unit;
        ImGui.setNextWindowPos(x, MARGIN * unit, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Dear ImGui's widgets", ImGuiWindowFlags.AlwaysAutoResize)) {
            if (ImGui.checkbox("Minecraft's font", minecraftFont.get())) minecraftFont.set(!minecraftFont.get());

            samples();
            ImGui.separator();
            ImGuiTheme theme = ImGuiTheme.dearImGui();
            theme.push();
            ImGui.text("The same under its conventional theme");
            ImGui.pushID("plain");
            samples();
            ImGui.popID();
            theme.pop();
        }

        ImGui.end();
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

        if (ImGuiPanel.MENU.begin("Look list", 0)) {
            for (int i = 1; i <= 20; i++) {
                ImGuiWidgets.label(Component.literal("Line number " + i));
            }
        }

        ImGuiPanel.MENU.end();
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
                    .withStyle(ImGuiButtonStyle.BLUE)
                    .withSize(DIALOG_WIDTH * unit, 20.0F * unit)
                    .submit();
        }

        ImGuiPanel.LIGHT.end();
    }
}
