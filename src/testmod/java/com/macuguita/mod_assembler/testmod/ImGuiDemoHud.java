package com.macuguita.mod_assembler.testmod;

import com.macuguita.mod_assembler.client.api.ImGuiHudEvents;
import com.macuguita.mod_assembler.client.api.render.ImGuiEntityView;
import com.macuguita.mod_assembler.client.api.render.ImGuiItems;
import com.macuguita.mod_assembler.client.api.render.ImGuiText;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ImGuiDemoHud {
    private static final float WIDTH = 420.0F;
    private static final float BOTTOM_MARGIN = 80.0F;
    private static final float HELD_ITEM = 32.0F;
    private static final int FLAGS = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoInputs
            | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoFocusOnAppearing;

    private static boolean shown;

    private ImGuiDemoHud() {}

    public static void register() {
        ImGuiHudEvents.RENDER.register(ImGuiDemoHud::render);
    }

    static boolean isShown() {
        return shown;
    }

    static void toggle() {
        shown = !shown;
    }

    private static void render(float partialTick) {
        if (!shown) return;

        float x = ImGui.getIO().getDisplaySizeX() / 2.0F;
        float y = ImGui.getIO().getDisplaySizeY() - BOTTOM_MARGIN;

        // Anchored by the bottom center
        ImGui.setNextWindowPos(x, y, ImGuiCond.Always, 0.5F, 1.0F);
        ImGui.setNextWindowSize(WIDTH, 0.0F, ImGuiCond.Always);

        if (ImGui.begin("Mod Assembler HUD demo", FLAGS)) {
            ImGui.textColored(1.0F, 0.85F, 0.3F, 1.0F, "Villager");
            ImGui.separator();
            ImGui.textWrapped("This box is drawn by Dear ImGui on top of the game. You can keep walking around, "
                    + "as the mouse and keyboard still control Minecraft.");

            LocalPlayer player = Minecraft.getInstance().player;

            if (player != null) {
                ImGuiItems.image(player.getMainHandItem(), HELD_ITEM);
                ImGui.sameLine();

                if (!player.getMainHandItem().isEmpty()) {
                    ImGuiText.of(player.getMainHandItem().getHoverName()).withShadow().submit();
                    ImGui.sameLine();
                }

                ImGuiEntityView.of(player).image(HELD_ITEM, HELD_ITEM * 2.0F);
            }
        }

        ImGui.end();
    }
}
