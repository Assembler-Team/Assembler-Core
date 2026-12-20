package com.macuguita.assembler_core.client.api.theme;

import java.util.Objects;

import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.widget.ImGuiButton;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets;
import com.macuguita.assembler_core.client.impl.theme.BuiltinThemes;
import com.macuguita.assembler_core.client.impl.theme.DearImGuiTheme;
import com.macuguita.assembler_core.client.impl.theme.FontTheme;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * The look of Dear ImGui's own widgets: their colors, borders, rounding and spacing.
 *
 * <p>Interfaces get {@linkplain #dearImGui() Dear ImGui's own look} unless they ask for another one, such as the
 * {@linkplain #assembler() Assembler look}: an {@link ImGuiScreen} by overriding {@link ImGuiScreen#theme()}, a part
 * of an interface or a HUD listener by pushing a theme around it.
 *
 * <p>Usage:
 * <pre>
 * 1. theme = ImGuiTheme.assembler()
 * 2. theme.push()
 * 3. submit widgets
 * 4. theme.pop()
 * </pre>
 *
 * <p>A theme changes ImGui's style and, for some, its font. The textured widgets of {@link ImGuiWidgets},
 * {@link ImGuiButton} and {@link ImGuiPanel} keep their textures under the two themes here; resource packs can replace
 * those, and a theme made with {@link #builder} can use others.
 * Spacing and borders of the Assembler look follow Minecraft's GUI scale. Text of Dear ImGui's own widgets and of text
 * fields uses ImGui's current font unless the theme is given {@linkplain #withFont another}. Render thread only.
 */
@ApiStatus.NonExtendable
public interface ImGuiTheme {
    /**
     * The look of Assembler Core: flat, square gray widgets with black borders, matching the textured widgets.
     *
     * @return the theme
     */
    @Contract(pure = true)
    static ImGuiTheme assembler() {
        return BuiltinThemes.ASSEMBLER;
    }

    /**
     * The default: Dear ImGui's conventional appearance, with its default font and its style as it is before any
     * theme, including changes made to {@code ImGui.getStyle()}. Pushing it returns to that look inside another theme.
     *
     * @return the theme
     */
    @Contract(pure = true)
    static ImGuiTheme dearImGui() {
        return DearImGuiTheme.INSTANCE;
    }

    /**
     * Starts a theme of your own, with its own colors, spacing and sprites for the textured widgets.
     *
     * @param base the theme that supplies everything not set, such as {@link #assembler()}
     * @return a builder of the theme
     */
    @Contract(value = "_ -> new", pure = true)
    static ImGuiThemeBuilder builder(ImGuiTheme base) {
        Objects.requireNonNull(base, "base");

        return new ImGuiThemeBuilder(base);
    }

    /**
     * This theme with another font for ImGui's widgets and text fields, such as
     * {@code ImGuiTheme.assembler().withFont(ImGuiFont.minecraft())}. The textured widgets' labels are always drawn
     * with Minecraft's fonts.
     *
     * @param font the font
     * @return the theme with that font
     */
    @Contract(value = "_ -> new", pure = true)
    default ImGuiTheme withFont(ImGuiFont font) {
        Objects.requireNonNull(font, "font");

        return new FontTheme(this, font);
    }

    /**
     * Applies the theme to everything submitted until {@link #pop()}. Themes nest.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void push();

    /**
     * Undoes the last {@link #push()}.
     *
     * @throws IllegalStateException if called outside an ImGui frame
     */
    void pop();
}
