package com.macuguita.assembler_core.client.api.render;

import java.util.Objects;
import java.util.Optional;

import com.macuguita.assembler_core.client.api.theme.ImGuiFont;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
//? if >=26.4
//import net.minecraft.util.Unit;
import net.minecraft.network.chat.TextColor;

/**
 * Shows Minecraft text components with Dear ImGui.
 *
 * <p>Translations and text colors are applied. Other formatting, such as bold or italics, is not, and characters the
 * current ImGui font lacks show as a replacement character. The default font covers Latin, Greek and Cyrillic among
 * others, and Chinese, Japanese and Korean as far as the game's language uses them; see {@link ImGuiFont}.
 */
public final class ImGuiComponents {
    private ImGuiComponents() {}

    /**
     * Submits a line of text showing a component. Parts without a color of their own use the style's text color.
     *
     * @param component the component, which should not contain line breaks
     * @throws IllegalStateException if called outside an ImGui frame
     */
    public static void text(Component component) {
        Objects.requireNonNull(component, "component");
        ImGuiBackend.requireFrame();

        boolean[] continuing = {false};
        ImGui.beginGroup();

        try {
            component.visit((style, part) -> {
                if (part.isEmpty()) return Optional.empty();
                if (continuing[0]) ImGui.sameLine(0.0F, 0.0F);

                part(style, part);
                continuing[0] = true;
                return Optional.empty();
            },
                    //? if >=26.4
                    //Unit.INSTANCE,
                    Style.EMPTY);

            // An empty component still takes up its line
            if (!continuing[0]) ImGui.newLine();
        } finally {
            ImGui.endGroup();
        }
    }

    private static void part(Style style, String text) {
        TextColor color = style.getColor();

        if (color == null) {
            ImGui.textUnformatted(text);
            return;
        }

        int rgb = color.getValue();
        ImGui.pushStyleColor(ImGuiCol.Text, (rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F, 1.0F);
        ImGui.textUnformatted(text);
        ImGui.popStyleColor();
    }
}
