package com.macuguita.mod_assembler.client.impl.font;

import com.macuguita.mod_assembler.client.api.theme.ImGuiFont;
import com.macuguita.mod_assembler.client.impl.Checks;
import com.macuguita.mod_assembler.client.impl.ImGuiBackend;
import imgui.ImFont;
import imgui.ImGui;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public record ImGuiFontImpl(ResourceLocation file, float size) implements ImGuiFont {
    public static ImGuiFont create(ResourceLocation file, float size) {
        Checks.requirePositive(size, "Font size");

        return new ImGuiFontImpl(file, size);
    }

    @Override
    public void preload() {
        ImGuiFontAtlas.preload(this);
    }

    @Override
    public void push() {
        ImGui.pushFont(imFont());
    }

    @Override
    public ImFont imFont() {
        ImGuiBackend.requireFrame();

        return ImGuiFontAtlas.get(this).orElseGet(ImGui::getFont);
    }
}
