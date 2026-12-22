package com.macuguita.assembler_core.client.impl.font;

import com.macuguita.assembler_core.client.api.theme.ImGuiFont;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.imgui.ImFont;
import com.macuguita.imgui.ImGui;
import org.jetbrains.annotations.ApiStatus;

/**
 * Minecraft's default font as a Dear ImGui font, always at the size of Minecraft's own text.
 */
@ApiStatus.Internal
public enum MinecraftImGuiFont implements ImGuiFont {
    INSTANCE;

    // The height of a line of Minecraft's text in GUI pixels
    static final int SIZE = 9;

    @Override
    public void preload() {
        ImGuiFontAtlas.preloadMinecraft();
    }

    @Override
    public void push() {
        ImGui.pushFont(imFont());
    }

    @Override
    public ImFont imFont() {
        ImGuiBackend.requireFrame();

        return ImGuiFontAtlas.minecraft().orElseGet(ImGui::getFont);
    }

    @Override
    public float size() {
        ImGuiBackend.requireFrame();

        return SIZE * GuiScales.guiPixel();
    }
}
