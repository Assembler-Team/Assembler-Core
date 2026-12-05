package com.macuguita.mod_assembler.testmod.screen;

import java.nio.file.Path;

import com.macuguita.mod_assembler.client.api.ImGuiFileDialogs;
import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.testmod.Screens;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A screen to use while watching the world, with the system's file dialogs.
 */
public final class ToolsDemoScreen extends ImGuiScreen {
    private static final float WINDOW_OFFSET = 40.0F;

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

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
