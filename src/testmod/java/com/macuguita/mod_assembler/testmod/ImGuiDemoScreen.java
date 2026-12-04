package com.macuguita.mod_assembler.testmod;

import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import net.minecraft.network.chat.Component;

public final class ImGuiDemoScreen extends ImGuiScreen {
    private static final float WINDOW_OFFSET = 40.0F;

    private int clicks;
    private String clickText = "Clicks: 0";

    public ImGuiDemoScreen() {
        super(Component.translatable("screen.mod_assembler_testmod.demo"));
    }

    @Override
    public void renderImGui() {
        ImGui.setNextWindowPos(WINDOW_OFFSET, WINDOW_OFFSET, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Mod Assembler", ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGui.text("Dear ImGui is running inside Minecraft.");

            if (ImGui.button("Click me")) {
                clicks++;
                clickText = "Clicks: " + clicks;
            }

            ImGui.sameLine();
            ImGui.text(clickText);

            if (ImGui.checkbox("Show demo HUD", ImGuiDemoHud.isShown())) ImGuiDemoHud.toggle();

            if (ImGui.button("Close")) onClose();
        }

        ImGui.end();
    }
}
