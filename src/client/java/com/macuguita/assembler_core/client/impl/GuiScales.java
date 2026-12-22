package com.macuguita.assembler_core.client.impl;

import com.macuguita.imgui.ImGui;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class GuiScales {
    private GuiScales() {}

    // Minecraft scales by framebuffer pixels, while ImGui counts in window coordinates
    public static float guiPixel() {
        return (float) Minecraft.getInstance().getWindow().getGuiScale() / framebufferScale();
    }

    public static float framebufferScale() {
        float scale = ImGui.getIO().getDisplayFramebufferScaleX();

        return scale > 0.0F ? scale : 1.0F;
    }
}
