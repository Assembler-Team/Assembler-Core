package com.macuguita.assembler_core.client.impl.widget;

import java.util.List;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImGui;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * Pictures that are buttons by themselves, with no button frame behind them, such as the reset button of the config
 * screen.
 */
@ApiStatus.Internal
public final class FlatIconButtons {
    private FlatIconButtons() {}

    /**
     * Submits the button: the library's sprite of that name, or the one with {@code _highlighted} after its name while
     * the mouse is on it.
     *
     * @param id the ImGui id of the button
     * @param sprite the name of the sprite, in the library's namespace
     * @param name what the button does, shown when the mouse is on it
     * @param size its width and height, in ImGui pixels
     * @return whether it was clicked
     */
    public static boolean submit(String id, String sprite, Component name, float size) {
        boolean clicked = submitSilent(id, sprite, name, size);

        if (clicked) ClickSounds.play(ThemeLook.ANY_WIDGET);

        return clicked;
    }

    /**
     * Like {@link #submit(String, String, Component, float)}, without playing a click sound, for a button that makes a
     * sound of its own.
     */
    public static boolean submitSilent(String id, String sprite, Component name, float size) {
        ImGuiBackend.requireFrame();

        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton(id, size, size);
        boolean hovered = ImGui.isItemHovered();

        if (ImGui.isItemVisible()) {
            ResourceLocation shown = Skin.sprite(hovered ? sprite + "_highlighted" : sprite);
            ImGuiSprite.of(ThemeLook.sprite(shown)).draw(ImGui.getWindowDrawList(), x, y, size, size);
        }

        if (hovered) TexturedWidgets.tooltip(List.of(name));

        return clicked;
    }
}
