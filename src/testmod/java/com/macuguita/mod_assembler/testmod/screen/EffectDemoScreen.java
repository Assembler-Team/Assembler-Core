package com.macuguita.mod_assembler.testmod.screen;

import java.util.List;

import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.api.render.ImGuiText;
import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffects;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Shader effects on text.
 */
public final class EffectDemoScreen extends ImGuiScreen {
    private static final List<Component> LINES = List.of(
            line("wave + rainbow + outline", ImGuiTextEffects.WAVE, ImGuiTextEffects.RAINBOW,
                    ImGuiTextEffects.OUTLINE),
            line("fast green wave", ImGuiTextEffects.WAVE.withValue("SPEED", 3.0F),
                    ImGuiTextEffects.GRADIENT.withColor("FROM", 0x80FF80).withColor("TO", 0x008040)),
            line("shake", ImGuiTextEffects.SHAKE),
            line("wave", ImGuiTextEffects.WAVE),
            line("grow", ImGuiTextEffects.GROW),
            line("rainbow", ImGuiTextEffects.RAINBOW),
            line("gradient", ImGuiTextEffects.GRADIENT),
            line("outline", ImGuiTextEffects.OUTLINE),
            line("glow", ImGuiTextEffects.GLOW),
            line("fade", ImGuiTextEffects.FADE),
            line("blink", ImGuiTextEffects.BLINK),
            line("vertical_shadow", ImGuiTextEffects.VERTICAL_SHADOW));
    private static final float WINDOW_OFFSET = 20.0F;
    private static final float WIDTH = 320.0F;
    private static final float HEIGHT = 420.0F;

    private final Screen parent;

    public EffectDemoScreen(Screen parent) {
        super(Component.literal("Text effects"));
        this.parent = parent;
    }

    private static Component line(String name, ImGuiTextEffect... effects) {
        return Component.literal(name).setStyle(Style.EMPTY.mod_assembler$withTextEffects(effects));
    }

    @Override
    public void renderImGui() {
        ImGui.setNextWindowPos(WINDOW_OFFSET, WINDOW_OFFSET, ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSize(WIDTH, HEIGHT, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Text effects", ImGuiWindowFlags.NoSavedSettings)) {
            if (ImGui.button("Back")) onClose();

            LINES.forEach(line -> ImGuiText.of(line).withShadow().submit());
        }

        ImGui.end();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
