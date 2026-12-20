package com.macuguita.assembler_core.client.api.widget;

import java.util.Objects;

import com.macuguita.assembler_core.client.impl.widget.Skin;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * What a button is for, which decides how it looks. The library has a few, and mods make as many of their own as they
 * need.
 *
 * <p>A style is named by the GUI sprite of its idle button. The ones under the mouse and disabled have
 * {@code _highlighted} and {@code _disabled} added to the path. Those are what the style looks like unless a theme
 * made with {@link com.macuguita.assembler_core.client.api.theme.ImGuiTheme#builder} replaces them.
 *
 * <p>Usage:
 * <pre>
 * 1. add textures/gui/sprites/button_success.png, its _highlighted and _disabled ones, and their .mcmeta files
 * 2. once, in a constant: ImGuiButtonStyle SUCCESS = ImGuiButtonStyle.of(yourmod:button_success)
 * 3. use it: ImGuiButton.of(label).withStyle(SUCCESS).submit()
 * </pre>
 */
public final class ImGuiButtonStyle {
    /** For most buttons. Gray in the Assembler look. */
    public static final ImGuiButtonStyle NORMAL = of(Skin.sprite("button"));
    /** For the main choice. Blue in the Assembler look. */
    public static final ImGuiButtonStyle PRIMARY = of(Skin.sprite("button_primary"));
    /** For choices that destroy something. Red in the Assembler look. */
    public static final ImGuiButtonStyle DANGER = of(Skin.sprite("button_danger"));
    /** The square background of icon buttons, behind their picture. */
    public static final ImGuiButtonStyle ICON = of(Skin.sprite("button_icon"));

    private final ResourceLocation normal;
    private final ResourceLocation highlighted;
    private final ResourceLocation disabled;

    private ImGuiButtonStyle(ResourceLocation sprite) {
        this.normal = sprite;
        this.highlighted = sprite.withPath(path -> path + "_highlighted");
        this.disabled = sprite.withPath(path -> path + "_disabled");
    }

    /**
     * Describes a style. Styles of the same sprite are equal.
     *
     * @param sprite the GUI sprite of the idle button
     * @return the style
     */
    @Contract(value = "_ -> new", pure = true)
    public static ImGuiButtonStyle of(ResourceLocation sprite) {
        return new ImGuiButtonStyle(Objects.requireNonNull(sprite, "sprite"));
    }

    /**
     * The GUI sprite of an idle button.
     *
     * @return the sprite's identifier
     */
    @Contract(pure = true)
    public ResourceLocation normalSprite() {
        return normal;
    }

    /**
     * The GUI sprite of a button under the mouse.
     *
     * @return the sprite's identifier
     */
    @Contract(pure = true)
    public ResourceLocation highlightedSprite() {
        return highlighted;
    }

    /**
     * The GUI sprite of a disabled button.
     *
     * @return the sprite's identifier
     */
    @Contract(pure = true)
    public ResourceLocation disabledSprite() {
        return disabled;
    }

    @Contract(value = "null -> false", pure = true)
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ImGuiButtonStyle style && style.normal.equals(normal);
    }

    @Contract(pure = true)
    @Override
    public int hashCode() {
        return normal.hashCode();
    }

    @Contract(pure = true)
    @Override
    public String toString() {
        return "ImGuiButtonStyle[" + normal + "]";
    }
}
