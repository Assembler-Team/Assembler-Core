package com.macuguita.mod_assembler.testmod.screen;

import java.nio.file.Path;

import com.macuguita.mod_assembler.client.api.ImGuiFileDialogs;
import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.api.render.ImGuiCanvas;
import com.macuguita.mod_assembler.testmod.Screens;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A screen to use while watching the world, with the system's file dialogs and Minecraft's own drawing.
 */
public final class ToolsDemoScreen extends ImGuiScreen {
    private static final float WINDOW_OFFSET = 40.0F;
    private static final float CANVAS_WIDTH = 240.0F;
    private static final float CANVAS_HEIGHT = 120.0F;
    private static final int INSET = 4;

    private final Screen parent;
    private String chosen = "Nothing chosen yet";
    private boolean background;

    public ToolsDemoScreen(Screen parent) {
        super(Component.translatable("screen.mod_assembler_testmod.tools"));
        this.parent = parent;
    }

    @Override
    public boolean drawsBackground() {
        return background;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderImGui() {
        ImGui.setNextWindowPos(WINDOW_OFFSET, WINDOW_OFFSET, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Tools", ImGuiWindowFlags.AlwaysAutoResize)) {
            if (ImGui.checkbox("Screen background", background)) background = !background;

            ImGui.separator();
            files();
            ImGui.separator();
            ImGui.text("Drawn the way Minecraft's screens draw:");
            ImGuiCanvas.image(CANVAS_WIDTH, CANVAS_HEIGHT, ToolsDemoScreen::paint);
            ImGui.separator();

            if (ImGui.button("Back")) onClose();
        }

        ImGui.end();
    }

    private void files() {
        Path folder = Minecraft.getInstance().gameDirectory.toPath();

        if (ImGui.button("Open a file...")) {
            ImGuiFileDialogs.open("Open a file", folder, "Images", "png", "jpg")
                    .thenAccept(path -> chosen = path.map(Path::toString).orElse("Cancelled"));
        }

        ImGui.sameLine();

        if (ImGui.button("Save a file...")) {
            ImGuiFileDialogs.save("Save a file", folder.resolve("notes.txt"), "Text", "txt")
                    .thenAccept(path -> chosen = path.map(Path::toString).orElse("Cancelled"));
        }

        ImGui.text(chosen);
    }

    // A background with a marker in each corner, an item, text, and a fill cut off by scissoring
    //? if >=26.1 {
    /*private static void paint(GuiGraphicsExtractor graphics, int width, int height) {
        corners(graphics, width, height);
        graphics.item(new ItemStack(Items.DIAMOND_SWORD), INSET * 2, INSET * 2);
        graphics.text(Minecraft.getInstance().font, "Minecraft text", INSET * 2, height / 2, 0xFFFFFFFF);
        graphics.enableScissor(INSET * 2, height - INSET * 6, width / 2, height - INSET * 2);
        graphics.fill(0, 0, width, height, 0x8000FF00);
        graphics.disableScissor();
    }

    private static void corners(GuiGraphicsExtractor graphics, int width, int height) {
    *///?} else {
    private static void paint(GuiGraphics graphics, int width, int height) {
        corners(graphics, width, height);
        graphics.renderItem(new ItemStack(Items.DIAMOND_SWORD), INSET * 2, INSET * 2);
        graphics.drawString(Minecraft.getInstance().font, "Minecraft text", INSET * 2, height / 2, 0xFFFFFFFF);
        graphics.enableScissor(INSET * 2, height - INSET * 6, width / 2, height - INSET * 2);
        graphics.fill(0, 0, width, height, 0x8000FF00);
        graphics.disableScissor();
    }

    private static void corners(GuiGraphics graphics, int width, int height) {
    //?}
        graphics.fill(0, 0, width, height, 0x80404080);
        graphics.fill(0, 0, INSET, INSET, 0xFFFF0000);
        graphics.fill(width - INSET, 0, width, INSET, 0xFFFFFF00);
        graphics.fill(0, height - INSET, INSET, height, 0xFF00FFFF);
        graphics.fill(width - INSET, height - INSET, width, height, 0xFFFF00FF);
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
