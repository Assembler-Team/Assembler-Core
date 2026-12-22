package com.macuguita.assembler_core.client.impl.widget;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.render.ImGuiSprite;
import com.macuguita.assembler_core.client.api.render.ImGuiText;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.GuiScales;
import com.macuguita.assembler_core.client.impl.ImGuiBackend;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.imgui.ImDrawList;
import com.macuguita.imgui.ImGui;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

@ApiStatus.Internal
public record ImGuiButtonImpl(Component label, @Nullable String id, ResourceLocation normal,
        ResourceLocation highlighted, ResourceLocation disabled, @Nullable ResourceLocation icon,
        @Nullable Float width, @Nullable Float height, Sizing sizing) implements ImGuiButton {
    private static final float HEIGHT = 20.0F;
    private static final float PADDING = 8.0F;
    private static final float ICON_SIZE = 16.0F;
    private static final float DISABLED_ICON_OPACITY = 0.4F;

    enum Sizing {
        FIXED_OR_FITTED,
        FILLED
    }

    public static ImGuiButton of(Component label) {
        ImGuiButtonStyle style = ImGuiButtonStyle.NORMAL;

        return new ImGuiButtonImpl(label, null, style.normalSprite(), style.highlightedSprite(),
                style.disabledSprite(), null, null, null, Sizing.FIXED_OR_FITTED);
    }

    @Override
    public ImGuiButton withStyle(ImGuiButtonStyle style) {
        Objects.requireNonNull(style, "style");

        return withSprites(style.normalSprite(), style.highlightedSprite(), style.disabledSprite());
    }

    @Override
    public ImGuiButton withSprites(ResourceLocation normal, ResourceLocation highlighted, ResourceLocation disabled) {
        Objects.requireNonNull(normal, "normal");
        Objects.requireNonNull(highlighted, "highlighted");
        Objects.requireNonNull(disabled, "disabled");

        return new ImGuiButtonImpl(label, id, normal, highlighted, disabled, icon, width, height, sizing);
    }

    @Override
    public ImGuiButton withIcon(ResourceLocation icon) {
        Objects.requireNonNull(icon, "icon");

        return new ImGuiButtonImpl(label, id, normal, highlighted, disabled, icon, width, height, sizing);
    }

    @Override
    public ImGuiButton withSize(float width, float height) {
        Checks.requirePositive(width, "Width");
        Checks.requirePositive(height, "Height");

        return new ImGuiButtonImpl(label, id, normal, highlighted, disabled, icon, width, height,
                Sizing.FIXED_OR_FITTED);
    }

    @Override
    public ImGuiButton filled() {
        return new ImGuiButtonImpl(label, id, normal, highlighted, disabled, icon, width, height, Sizing.FILLED);
    }

    @Override
    public ImGuiButton withId(String id) {
        Objects.requireNonNull(id, "id");

        return new ImGuiButtonImpl(label, id, normal, highlighted, disabled, icon, width, height, sizing);
    }

    @Override
    public boolean submit() {
        ImGuiBackend.requireFrame();

        float pixel = GuiScales.guiPixel();
        float buttonWidth = buttonWidth(pixel);
        float buttonHeight = height != null ? height : HEIGHT * pixel;
        float x = ImGui.getCursorScreenPosX();
        float y = ImGui.getCursorScreenPosY();
        String rawId = id != null && !id.isEmpty() ? id : label.getString();
        String buttonId = rawId.isEmpty() ? "##button" : "##" + rawId;
        boolean clicked = ImGui.invisibleButton(buttonId, buttonWidth, buttonHeight);
        boolean off = Skin.isLastItemDisabled();

        if (clicked) ClickSounds.play(normal);

        if (!ImGui.isItemVisible()) return clicked;

        ResourceLocation state;

        if (off) {
            state = disabled;
        } else if (ImGui.isItemHovered()) {
            state = highlighted;
        } else {
            state = normal;
        }

        ResourceLocation texture = ThemeLook.sprite(state);
        // Sprites of one's own have the label colors of an ordinary button
        ThemeLook.Inks inks = ThemeLook.inks(normal)
                .orElseGet(() -> ThemeLook.defaultInks(ImGuiButtonStyle.NORMAL.normalSprite()));
        ImDrawList drawList = ImGui.getWindowDrawList();
        ImGuiSprite.of(texture).draw(drawList, x, y, buttonWidth, buttonHeight);
        float labelX = x;
        float labelWidth = buttonWidth;

        if (icon != null) {
            float iconSize = Math.min(ICON_SIZE * pixel, Math.min(buttonWidth, buttonHeight));
            float inset = Math.max(0.0F, (buttonHeight - iconSize) / 2.0F);
            ImGuiSprite.of(icon)
                    .withAlpha(off ? DISABLED_ICON_OPACITY : 1.0F)
                    .draw(drawList, x + inset, y + inset, iconSize, iconSize);
            labelX += inset + iconSize;
            labelWidth -= inset + iconSize;
        }

        Skin.drawLabel(drawList, label, labelX, y, labelWidth, buttonHeight, off ? inks.second() : inks.first());

        return clicked;
    }

    private float buttonWidth(float pixel) {
        // An invisible button may not be empty
        if (sizing == Sizing.FILLED) return Math.max(pixel, ImGui.getContentRegionAvailX());
        if (width != null) return width;

        float iconWidth = icon != null ? (ICON_SIZE + PADDING / 2.0F) * pixel : 0.0F;

        return ImGuiText.of(label).width() + iconWidth + 2.0F * PADDING * pixel;
    }
}
