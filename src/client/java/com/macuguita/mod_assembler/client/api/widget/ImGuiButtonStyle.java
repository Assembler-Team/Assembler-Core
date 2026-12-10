package com.macuguita.mod_assembler.client.api.widget;

import com.macuguita.mod_assembler.client.impl.widget.Skin;
import net.minecraft.resources.ResourceLocation;

/**
 * What a {@link ImGuiButton} is for, which decides how it looks.
 */
public enum ImGuiButtonStyle {
    /** For most buttons. Gray in the Assembler look. */
    NORMAL("button"),
    /** For the main choice. Blue in the Assembler look. */
    PRIMARY("button_primary"),
    /** For choices that destroy something. Red in the Assembler look. */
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
