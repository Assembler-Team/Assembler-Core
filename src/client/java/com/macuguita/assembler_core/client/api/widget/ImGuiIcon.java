package com.macuguita.assembler_core.client.api.widget;

import java.util.Objects;

import com.macuguita.assembler_core.client.impl.widget.Skin;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * The picture on an icon button, for
 * {@link ImGuiWidgets#iconButton(ImGuiIcon, net.minecraft.network.chat.Component)}. The library has a few, and mods
 * make as many of their own as they need.
 *
 * <p>The picture is one GUI sprite of 16 by 16 GUI units, transparent around what it shows. The button behind it is
 * drawn separately, in {@link ImGuiButtonStyle#ICON}. The picture is multiplied by the label color of that style, so a
 * white one can be recolored by a theme.
 */
public final class ImGuiIcon {
    /** A cross. */
    public static final ImGuiIcon CLOSE = of(Skin.sprite("icon_close"));
    /** An arrow pointing left. */
    public static final ImGuiIcon LEFT = of(Skin.sprite("icon_left"));
    /** An arrow pointing right. */
    public static final ImGuiIcon RIGHT = of(Skin.sprite("icon_right"));
    /** A plus sign. */
    public static final ImGuiIcon PLUS = of(Skin.sprite("icon_plus"));
    /** A minus sign. */
    public static final ImGuiIcon MINUS = of(Skin.sprite("icon_minus"));
    /** A pen, for editing. */
    public static final ImGuiIcon PEN = of(Skin.sprite("icon_pen"));
    /** Undo. */
    public static final ImGuiIcon UNDO = of(Skin.sprite("icon_undo"));
    /** Redo. */
    public static final ImGuiIcon REDO = of(Skin.sprite("icon_redo"));

    private final ResourceLocation sprite;

    private ImGuiIcon(ResourceLocation sprite) {
        this.sprite = sprite;
    }

    /**
     * Describes an icon. Icons of the same sprite are equal.
     *
     * @param sprite the GUI sprite of the picture
     * @return the icon
     */
    @Contract(value = "_ -> new", pure = true)
    public static ImGuiIcon of(ResourceLocation sprite) {
        return new ImGuiIcon(Objects.requireNonNull(sprite, "sprite"));
    }

    /**
     * The GUI sprite of the picture.
     *
     * @return the sprite's identifier
     */
    @Contract(pure = true)
    public ResourceLocation sprite() {
        return sprite;
    }

    @Contract(value = "null -> false", pure = true)
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ImGuiIcon icon && icon.sprite.equals(sprite);
    }

    @Contract(pure = true)
    @Override
    public int hashCode() {
        return sprite.hashCode();
    }

    @Contract(pure = true)
    @Override
    public String toString() {
        return "ImGuiIcon[" + sprite + "]";
    }
}
