package com.macuguita.assembler_core.testmod;

import com.macuguita.assembler_core.client.api.ImGuiScreenEvents;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.type.ImString;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * A debugging window over Minecraft's screens and those of other mods, listing their widgets.
 */
public final class ScreenDebugWindow {
    private static final float POSITION = 20.0F;
    private static final float WIDTH = 360.0F;
    private static final float HEIGHT = 320.0F;
    private static final ImString NOTES = new ImString(256);

    private static boolean shown;

    private ScreenDebugWindow() {}

    public static void register() {
        ImGuiScreenEvents.RENDER.register((screen, partialTick) -> render(screen));
    }

    public static boolean isShown() {
        return shown;
    }

    public static void toggle() {
        shown = !shown;
    }

    private static void render(Screen screen) {
        if (!shown) return;

        ImGui.setNextWindowPos(POSITION, POSITION, ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSize(WIDTH, HEIGHT, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Screen debug")) {
            ImGui.text(screen.getClass().getSimpleName());

            if (ImGui.button("Stop showing this")) shown = false;

            ImGui.inputText("Notes", NOTES);
            ImGui.separator();
            ImGui.text("Widgets, unchecked ones are hidden:");
            int index = 0;

            for (GuiEventListener child : screen.children()) {
                if (!(child instanceof AbstractWidget widget)) continue;

                ImGui.pushID(index++);

                if (ImGui.checkbox(widget.getMessage().getString() + "##visible", isVisible(widget))) {
                    setVisible(widget, !isVisible(widget));
                }

                ImGui.popID();
            }
        }

        ImGui.end();
    }

    private static boolean isVisible(AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }

    private static void setVisible(AbstractWidget widget, boolean visible) {
        //? if >=26.4 {
        /*widget.setVisible(visible);
        *///?} else {
        widget.visible = visible;
        //?}
    }
}
