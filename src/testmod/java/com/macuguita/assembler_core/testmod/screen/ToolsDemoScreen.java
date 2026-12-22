package com.macuguita.assembler_core.testmod.screen;

import java.nio.file.Path;

import com.macuguita.assembler_core.client.api.FileDialogs;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiCanvas;
import com.macuguita.assembler_core.testmod.DemoItems;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A screen to use while watching the world, with the system's file dialogs and Minecraft's own drawing.
 */
public final class ToolsDemoScreen extends ImGuiScreen {
    private static final float WINDOW_OFFSET = 40.0F;
    private static final float CANVAS_WIDTH = 240.0F;
    private static final float CANVAS_HEIGHT = 120.0F;
    private static final int INSET = 4;

    private final Screen parent;
    private @Nullable ItemStack demoSword;
    private String chosen = "Nothing chosen yet";
    private boolean background;

    public ToolsDemoScreen(Screen parent) {
        super(Component.translatable("screen.assembler_core_testmod.tools"));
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
            ImGuiCanvas.image(CANVAS_WIDTH, CANVAS_HEIGHT, this::paint);
            ImGui.separator();

            if (ImGui.button("Back")) onClose();
        }

        ImGui.end();
    }

    private void files() {
        Path folder = Minecraft.getInstance().gameDirectory.toPath();

        if (ImGui.button("Open a file...")) {
            FileDialogs.open("Open a file", folder, "Images", "png", "jpg")
                    .thenAccept(path -> chosen = path.map(Path::toString).orElse("Cancelled"));
        }

        ImGui.sameLine();

        if (ImGui.button("Save a file...")) {
            FileDialogs.save("Save a file", folder.resolve("notes.txt"), "Text", "txt")
                    .thenAccept(path -> chosen = path.map(Path::toString).orElse("Cancelled"));
        }

        ImGui.pushTextWrapPos(ImGui.getCursorPosX() + CANVAS_WIDTH);
        ImGui.textWrapped(chosen);
        ImGui.popTextWrapPos();
    }

    // A background with a marker in each corner, an item, text, and a fill cut off by scissoring
    private void paint(GuiGraphics graphics, int width, int height) {
        corners(graphics, width, height);
        Minecraft mc = Minecraft.getInstance();
        ItemStack item = ItemStack.EMPTY;

        if (DemoItems.areComponentsBound(Items.DIAMOND_SWORD)) {
            if (demoSword == null) demoSword = DemoItems.stack(Items.DIAMOND_SWORD);
            item = demoSword;
        }

        //? if >=26.1 {
        /*if (!item.isEmpty()) graphics.item(item, INSET * 2, INSET * 2);
        graphics.text(mc.font, "Minecraft text", INSET * 2, height / 2, 0xFFFFFFFF);
        *///?} else {
        if (!item.isEmpty()) graphics.renderItem(item, INSET * 2, INSET * 2);
        graphics.drawString(mc.font, "Minecraft text", INSET * 2, height / 2, 0xFFFFFFFF);
        //?}
        graphics.enableScissor(INSET * 2, height - INSET * 6, width / 2, height - INSET * 2);
        graphics.fill(0, 0, width, height, 0x8000FF00);
        graphics.disableScissor();
    }

    private static void corners(GuiGraphics graphics, int width, int height) {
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
