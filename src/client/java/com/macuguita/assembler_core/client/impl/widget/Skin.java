package com.macuguita.assembler_core.client.impl.widget;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.texture.ImGuiSpriteImpl;
import com.macuguita.assembler_core.impl.AssemblerCoreConstants;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.internal.ImGui;
import com.macuguita.imgui.internal.flag.ImGuiItemFlags;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * What the textured widgets share. Lengths named in pixels are Minecraft GUI units.
 */
@ApiStatus.Internal
public final class Skin {
    private static final float SHADOW_OFFSET = 2.0F;
    private static final float SHADOW_OPACITY = 0.5F;
    // Minecraft's glyphs are this tall within their nine pixel line
    private static final float GLYPH_HEIGHT = 8.0F;
    private static final float LABEL_INSET = 2.0F;

    private Skin() {}

    public static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(AssemblerCoreConstants.MOD_ID, name);
    }

    // Whether the widget just submitted is between ImGui's beginDisabled and endDisabled. ImGui only tells this of
    // an item, so it cannot be asked beforehand
    static boolean isLastItemDisabled() {
        return (ImGui.getItemFlags() & ImGuiItemFlags.Disabled) != 0;
    }

    public static void drawShadowed(ImDrawList drawList, ImGuiSprite sprite, float x, float y, float width,
            float height) {
        float alpha = sprite instanceof ImGuiSpriteImpl impl ? impl.alpha() : 1.0F;
        float offset = SHADOW_OFFSET * GuiScales.guiPixel();
        sprite.withColor(0x000000).withAlpha(alpha * SHADOW_OPACITY).draw(drawList, x + offset, y + offset, width,
                height);
        sprite.draw(drawList, x, y, width, height);
    }

    // Centered on the area. A label too wide for it slides slowly from its start to its end and back
    static void drawLabel(ImDrawList drawList, Component label, float x, float y, float width, float height,
            int rgb) {
        float pixel = GuiScales.guiPixel();
        float space = width - 2.0F * LABEL_INSET * pixel;

        if (!(space > 0.0F)) return;

        ImGuiText text = ImGuiText.of(label).withShadow().withColor(rgb);
        float textWidth = text.width();
        float top = y + (height - GLYPH_HEIGHT * pixel) / 2.0F;

        if (textWidth <= space) {
            text.draw(drawList, x + (width - textWidth) / 2.0F, top);
            return;
        }

        text.scrolling(space).draw(drawList, x + LABEL_INSET * pixel, top);
    }

    // The color of ImGui's text, as Minecraft writes colors
    static int textColor() {
        int packed = ImGui.getColorU32(ImGuiCol.Text);

        return (packed & 0xFF) << 16 | (packed & 0xFF00) | (packed >> 16 & 0xFF);
    }
}
