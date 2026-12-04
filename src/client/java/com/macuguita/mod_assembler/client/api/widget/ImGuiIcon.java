package com.macuguita.mod_assembler.client.api.widget;

import com.macuguita.mod_assembler.client.impl.widget.Skin;
import net.minecraft.resources.ResourceLocation;

/**
 * The square picture buttons of the Assembler look, for
 * {@link ImGuiWidgets#iconButton(ImGuiIcon, net.minecraft.network.chat.Component)}.
 */
public enum ImGuiIcon {
    /** A cross. */
    CLOSE("icon_close"),
    /** An arrow pointing left. */
    LEFT("icon_left"),
    /** An arrow pointing right. */
    RIGHT("icon_right"),
    /** A plus sign. */
    PLUS("icon_plus"),
    /** A minus sign. */
    MINUS("icon_minus"),
    /** A pen, for editing. */
    PEN("icon_pen"),
    /** Undo. */
    UNDO("icon_undo"),
    /** Redo. */
    REDO("icon_redo");

    private final ResourceLocation sprite;

    ImGuiIcon(String name) {
        this.sprite = Skin.sprite(name);
    }

    /**
     * The GUI sprite of the idle button. The ones under the mouse and disabled have {@code _hover} and
     * {@code _disabled} added to the path.
     *
     * @return the sprite's identifier
     */
    public ResourceLocation sprite() {
        return sprite;
    }
}
