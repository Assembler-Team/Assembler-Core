package com.macuguita.mod_assembler.client.api.widget;

import com.macuguita.mod_assembler.client.impl.widget.Skin;
import net.minecraft.resources.ResourceLocation;

/**
 * The colors a {@link ImGuiButton} comes in.
 */
public enum ImGuiButtonStyle {
    /** Gray, for most buttons. */
    NORMAL("button"),
    /** Blue, for the main choice. */
    BLUE("button_blue"),
    /** Red, for choices that destroy something. */
    DANGER("button_danger");

    private final ResourceLocation normal;
    private final ResourceLocation highlighted;
    private final ResourceLocation disabled;

    ImGuiButtonStyle(String name) {
        this.normal = Skin.sprite(name);
        this.highlighted = Skin.sprite(name + "_highlighted");
        this.disabled = Skin.sprite(name + "_disabled");
    }

    /**
     * The GUI sprite of an idle button.
     *
     * @return the sprite's identifier
     */
    public ResourceLocation normalSprite() {
        return normal;
    }

    /**
     * The GUI sprite of a button under the mouse.
     *
     * @return the sprite's identifier
     */
    public ResourceLocation highlightedSprite() {
        return highlighted;
    }

    /**
     * The GUI sprite of a disabled button.
     *
     * @return the sprite's identifier
     */
    public ResourceLocation disabledSprite() {
        return disabled;
    }
}
