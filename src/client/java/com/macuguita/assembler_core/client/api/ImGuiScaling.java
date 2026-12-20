package com.macuguita.assembler_core.client.api;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import org.jetbrains.annotations.Contract;

/**
 * Converts between Minecraft's GUI units, which follow the "GUI Scale" video setting, and Dear ImGui's coordinates,
 * which are those of the window.
 *
 * <p>Usage, inside {@link ImGuiScreen#renderImGui()} or {@link ImGuiHudEvents#RENDER}, for a layout that should look
 * as large as Minecraft's own:
 * <pre>
 * 1. write sizes in GUI units, as for a Minecraft screen
 * 2. convert them with ImGuiScaling.toImGui(size) when handing them to ImGui
 * </pre>
 *
 * <p>{@link ImGuiText} and {@link ImGuiSprite} are sized like Minecraft's GUI already. All methods must be called
 * on the render thread, inside an ImGui frame.
 */
public final class ImGuiScaling {
    private ImGuiScaling() {}

    /**
     * {@return the length of one Minecraft GUI unit in ImGui coordinates}
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    public static float guiPixel() {
        ImGuiBackend.requireFrame();

        return GuiScales.guiPixel();
    }

    /**
     * Converts a length from Minecraft GUI units to ImGui coordinates.
     *
     * @param guiLength the length in GUI units
     * @return the length in ImGui coordinates
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    public static float toImGui(float guiLength) {
        return guiLength * guiPixel();
    }

    /**
     * Converts a length from ImGui coordinates to Minecraft GUI units.
     *
     * @param imGuiLength the length in ImGui coordinates
     * @return the length in GUI units
     * @throws IllegalStateException if called outside an ImGui frame
     */
    @Contract(pure = true)
    public static float toGui(float imGuiLength) {
        return imGuiLength / guiPixel();
    }
}
