package com.macuguita.assembler_core.testmod.screen;

import java.util.List;

import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.api.text.TextEffects;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Shader effects on text.
 */
public final class EffectDemoScreen extends ImGuiScreen {
    private static final List<Component> LINES = List.of(
            line("wave + rainbow + outline", TextEffects.WAVE, TextEffects.RAINBOW,
                    TextEffects.OUTLINE),
            line("fast green wave", own("fast_wave"), own("green_gradient")),
            line("shake", TextEffects.SHAKE),
            line("wave", TextEffects.WAVE),
            line("grow", TextEffects.GROW),
            line("rainbow", TextEffects.RAINBOW),
            line("gradient", TextEffects.GRADIENT),
            line("outline", TextEffects.OUTLINE),
            line("glow", TextEffects.GLOW),
            line("fade", TextEffects.FADE),
            line("blink", TextEffects.BLINK),
            line("vertical_shadow", TextEffects.VERTICAL_SHADOW));
    private static final float WINDOW_OFFSET = 20.0F;
    private static final float WIDTH = 320.0F;
    private static final float HEIGHT = 420.0F;

    private final Screen parent;

    public EffectDemoScreen(Screen parent) {
        super(Component.translatable("screen.assembler_core_testmod.effects"));
        this.parent = parent;
    }

    // Effects of the test mod, copies of the library's with other numbers
    private static TextEffect own(String name) {
        return TextEffect.of(ResourceLocation.fromNamespaceAndPath("assembler_core_testmod", name));
    }

    private static Component line(String name, TextEffect... effects) {
        return Component.literal(name).setStyle(Style.EMPTY.assembler_core$withTextEffects(effects));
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
        Screens.open(parent);
    }
}
