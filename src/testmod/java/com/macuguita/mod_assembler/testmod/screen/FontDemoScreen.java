package com.macuguita.mod_assembler.testmod.screen;

import com.macuguita.mod_assembler.client.api.ImGuiScreen;
import com.macuguita.mod_assembler.client.api.theme.ImGuiFont;
import com.macuguita.mod_assembler.testmod.Screens;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Fonts of one's own in Dear ImGui widgets. No fonts are shipped with the test mod: put TrueType files at the paths
 * below, in a resource pack or in the test mod's resources, to try it.
 */
public final class FontDemoScreen extends ImGuiScreen {
    private static final ResourceLocation MAIN = ResourceLocation.fromNamespaceAndPath("mod_assembler_testmod", "font/demo.ttf");
    // Meant for a font with characters the other lacks, such as Chinese ones
    private static final ResourceLocation FALLBACK =
            ResourceLocation.fromNamespaceAndPath("mod_assembler_testmod", "font/fallback.ttf");
    private static final ImGuiFont TEXT = ImGuiFont.of(MAIN, 16.0F);
    private static final ImGuiFont TITLE = ImGuiFont.of(MAIN, 24.0F);
    private static final String SAMPLE = "Latin: Fa\u00e7ade \u0141\u00f3d\u017a - Greek: "
            + "\u0393\u03b5\u03b9\u03ac - Cyrillic: \u041f\u0440\u0438\u0432\u0435\u0442 - Chinese: "
            + "\u4f60\u597d\u4e16\u754c - Japanese: \u3053\u3093\u306b\u3061\u306f";
    private static final int TEXT_CAPACITY = 512;
    private static final float WINDOW_OFFSET = 40.0F;
    private static final float WIDTH = 560.0F;

    private final Screen parent;
    private final ImString typed = new ImString(SAMPLE, TEXT_CAPACITY);
    private boolean fallbackChecked;

    public FontDemoScreen(Screen parent) {
        super(Component.translatable("screen.mod_assembler_testmod.fonts"));
        this.parent = parent;
    }

    // Fallbacks affect every interface, so this one is only added where the file exists
    private void ensureFallback() {
        if (fallbackChecked) return;

        fallbackChecked = true;

        if (Minecraft.getInstance().getResourceManager().getResource(FALLBACK).isPresent()) {
            // Only the common characters, as all of a Chinese font take much video memory
            ImGuiFont.addFallback(FALLBACK, ImGui.getIO().getFonts().getGlyphRangesChineseSimplifiedCommon());
        }
    }

    @Override
    public void renderImGui() {
        ensureFallback();
        ImGui.setNextWindowPos(WINDOW_OFFSET, WINDOW_OFFSET, ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSize(WIDTH, 0.0F);

        if (ImGui.begin("Fonts", ImGuiWindowFlags.NoSavedSettings)) {
            TITLE.push();
            ImGui.text("A title in a font of its own");
            ImGui.popFont();
            ImGui.textWrapped("Default font: " + SAMPLE);
            ImGui.separator();
            TEXT.push();
            ImGui.textWrapped("Demo font: " + SAMPLE);
            ImGui.inputTextMultiline("##typed", typed, -1.0F, ImGui.getTextLineHeight() * 5.0F);
            ImGui.popFont();

            if (ImGui.button("Back")) onClose();
        }

        ImGui.end();
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
