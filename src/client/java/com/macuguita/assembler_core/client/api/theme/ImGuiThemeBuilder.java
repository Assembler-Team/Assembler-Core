package com.macuguita.assembler_core.client.api.theme;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle;
import com.macuguita.assembler_core.client.api.widget.ImGuiIcon;
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel;
import com.macuguita.assembler_core.client.impl.Checks;
import com.macuguita.assembler_core.client.impl.Tints;
import com.macuguita.assembler_core.client.impl.theme.CustomTheme;
import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import com.macuguita.assembler_core.client.impl.widget.Skin;
import com.macuguita.imgui.flag.ImGuiCol;
import com.macuguita.imgui.flag.ImGuiStyleVar;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

/**
 * Makes a theme of your own out of another one, with its own colors, spacing, sprites and click sounds for the textured
 * widgets.
 * Get one from {@link ImGuiTheme#builder}.
 *
 * <p>Usage:
 * <pre>
 * 1. once, in a constant:
 *    ImGuiTheme theme = ImGuiTheme.builder(ImGuiTheme.assembler())
 *            .color(ImGuiCol.Button, 0x7A4A2B)
 *            .styleVar(ImGuiStyleVar.FrameRounding, 2)
 *            .panel(ImGuiPanel.LIGHT, yourmod:parchment, 0x3B2A1A, 0xE8D8B0)
 *            .button(ImGuiButtonStyle.NORMAL, yourmod:button, yourmod:button_hover, yourmod:button_off)
 *            .build()
 * 2. return it from ImGuiScreen.theme(), or theme.push() and theme.pop() around widgets
 * </pre>
 *
 * <p>What is not set stays as in the base theme. Sprites are GUI sprites, under
 * {@code assets/<namespace>/textures/gui/sprites/}, scaled as their {@code .mcmeta} files say. A replaced sprite is
 * replaced only while the theme is pushed, so other mods keep their looks.
 */
public final class ImGuiThemeBuilder {
    private final ImGuiTheme base;
    private final Map<Integer, CustomTheme.StyleColor> colors = new LinkedHashMap<>();
    private final Map<Integer, CustomTheme.StyleValue> values = new LinkedHashMap<>();
    private final Map<ResourceLocation, ResourceLocation> sprites = new HashMap<>();
    private final Map<ResourceLocation, ThemeLook.Inks> inks = new HashMap<>();
    private final Map<ResourceLocation, Map<Integer, Integer>> panelColors = new HashMap<>();
    private final Map<ResourceLocation, Optional<SoundEvent>> sounds = new HashMap<>();

    private enum Arity {
        SINGLE,
        PAIR
    }

    ImGuiThemeBuilder(ImGuiTheme base) {
        this.base = base;
    }

    /**
     * Sets an opaque color of Dear ImGui's widgets.
     *
     * @param imGuiCol which one, an {@code ImGuiCol} constant
     * @param rgb the color as {@code 0xRRGGBB}
     * @return this builder
     * @throws IllegalArgumentException if there is no such color
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder color(int imGuiCol, int rgb) {
        return color(imGuiCol, rgb, 1.0F);
    }

    /**
     * Sets a color of Dear ImGui's widgets.
     *
     * @param imGuiCol which one, an {@code ImGuiCol} constant
     * @param rgb the color as {@code 0xRRGGBB}
     * @param alpha the opacity, from 0 to 1
     * @return this builder
     * @throws IllegalArgumentException if there is no such color or the opacity is out of range
     */
    @Contract(value = "_, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder color(int imGuiCol, int rgb, float alpha) {
        requireColor(imGuiCol);
        Checks.requireOpacity(alpha);

        colors.put(imGuiCol, new CustomTheme.StyleColor(imGuiCol, rgb & Tints.WHITE, alpha));
        return this;
    }

    /**
     * Sets a style variable of one number, such as a rounding or a border size. Lengths are in Minecraft GUI units.
     *
     * @param imGuiStyleVar which one, an {@code ImGuiStyleVar} constant
     * @param value the number
     * @return this builder
     * @throws IllegalArgumentException if there is no such variable, it takes two numbers or the number is not finite
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder styleVar(int imGuiStyleVar, float value) {
        return value(imGuiStyleVar, value, 0.0F, Arity.SINGLE);
    }

    /**
     * Sets a style variable of two numbers, such as a padding or a spacing. Lengths are in Minecraft GUI units;
     * alignments are fractions from 0 to 1.
     *
     * @param imGuiStyleVar which one, an {@code ImGuiStyleVar} constant
     * @param x the horizontal number
     * @param y the vertical number
     * @return this builder
     * @throws IllegalArgumentException if there is no such variable, it takes one number or a number is not finite
     */
    @Contract(value = "_, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder styleVar(int imGuiStyleVar, float x, float y) {
        return value(imGuiStyleVar, x, y, Arity.PAIR);
    }

    /**
     * Replaces the sprites of {@link com.macuguita.assembler_core.client.api.widget.ImGuiButton} in one style.
     * {@link ImGuiButtonStyle#NORMAL} is also what choices use.
     *
     * @param style the style whose sprites are replaced
     * @param normal the sprite of an idle button
     * @param highlighted the sprite of a button under the mouse
     * @param disabled the sprite of a disabled button
     * @return this builder
     */
    @Contract(value = "_, _, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder button(ImGuiButtonStyle style, ResourceLocation normal, ResourceLocation highlighted,
            ResourceLocation disabled) {
        Objects.requireNonNull(style, "style");
        replace(style.normalSprite(), normal);
        replace(style.highlightedSprite(), highlighted);
        replace(style.disabledSprite(), disabled);
        return this;
    }

    /**
     * Sets the sound of clicking the textured widgets that can be clicked: buttons, icon buttons, choices and toggles.
     * It is Minecraft's button click otherwise. Sounds given to single styles before are forgotten.
     *
     * @param sound the sound, which a mod may also leave unregistered and only list in its {@code sounds.json}; or
     *         {@code null} for silence
     * @return this builder
     */
    @Contract(value = "_ -> this", mutates = "this")
    public ImGuiThemeBuilder clickSound(@Nullable SoundEvent sound) {
        sounds.clear();
        sounds.put(ThemeLook.ANY_WIDGET, Optional.ofNullable(sound));
        return this;
    }

    /**
     * Sets the sound of clicking buttons of one style only, such as a graver one for
     * {@link ImGuiButtonStyle#DANGER}. {@link ImGuiButtonStyle#ICON} is the style of icon buttons.
     *
     * @param style the style
     * @param sound the sound, or {@code null} for silence
     * @return this builder
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder clickSound(ImGuiButtonStyle style, @Nullable SoundEvent sound) {
        Objects.requireNonNull(style, "style");
        sounds.put(style.normalSprite(), Optional.ofNullable(sound));
        return this;
    }

    /**
     * Sets the colors of the labels of buttons in one style, which are white and gray otherwise. On an icon button the
     * picture is multiplied by them.
     *
     * @param style the style
     * @param rgb the color as {@code 0xRRGGBB}
     * @param disabledRgb the color on a disabled button
     * @return this builder
     */
    @Contract(value = "_, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder buttonText(ImGuiButtonStyle style, int rgb, int disabledRgb) {
        Objects.requireNonNull(style, "style");
        inks.put(style.normalSprite(), inksOf(rgb, disabledRgb));
        return this;
    }

    /**
     * Replaces the background of a panel, with the colors that go with it. Dear ImGui's widgets on it take the theme's
     * colors, without the lighter ones {@link ImGuiPanel#LIGHT} gives them otherwise.
     *
     * @param panel the panel to replace
     * @param sprite the background
     * @param textRgb the color of text on it, as {@code 0xRRGGBB}
     * @param popupRgb the color of popups opened from it, such as the list of a combo box
     * @return this builder
     */
    @Contract(value = "_, _, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder panel(ImGuiPanel panel, ResourceLocation sprite, int textRgb, int popupRgb) {
        Objects.requireNonNull(panel, "panel");
        replace(panel.sprite(), sprite);
        inks.put(panel.sprite(), inksOf(textRgb, popupRgb));
        return this;
    }

    /**
     * Sets a color Dear ImGui's widgets have only on one panel, over what {@link #color} says. On
     * {@link ImGuiPanel#LIGHT} the base theme usually has lighter ones; setting a color with {@link #color}, or a
     * background with {@link #panel}, drops those inherited from it.
     *
     * @param panel the panel the widgets are on
     * @param imGuiCol which color, an {@code ImGuiCol} constant
     * @param rgb the color as {@code 0xRRGGBB}
     * @return this builder
     * @throws IllegalArgumentException if there is no such color
     */
    @Contract(value = "_, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder panelColor(ImGuiPanel panel, int imGuiCol, int rgb) {
        Objects.requireNonNull(panel, "panel");
        requireColor(imGuiCol);
        panelColors.computeIfAbsent(panel.sprite(), key -> new HashMap<>()).put(imGuiCol, rgb & Tints.WHITE);
        return this;
    }

    /**
     * Replaces the picture of an icon. The button behind it is that of {@link ImGuiButtonStyle#ICON}, replaced with
     * {@link #button}.
     *
     * @param icon the icon to replace
     * @param sprite the picture, shown 16 by 16 GUI units
     * @return this builder
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder icon(ImGuiIcon icon, ResourceLocation sprite) {
        Objects.requireNonNull(icon, "icon");
        replace(icon.sprite(), sprite);
        return this;
    }

    /**
     * Replaces the switch of a toggle, shown 22 by 12 GUI units.
     *
     * @param on the switch when on
     * @param off the switch when off
     * @return this builder
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder toggle(ResourceLocation on, ResourceLocation off) {
        replace(Skin.sprite("toggle_on"), on);
        replace(Skin.sprite("toggle_off"), off);
        return this;
    }

    /**
     * Replaces the pictures of a slider: its track, shown 12 GUI units tall at any width (a nine slice suits it), and
     * its handle, shown 7 by 14.
     *
     * @param track the track
     * @param handle the handle
     * @param highlighted the handle under the mouse or being dragged
     * @param disabled the handle of a slider that cannot be used
     * @return this builder
     */
    @Contract(value = "_, _, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder slider(ResourceLocation track, ResourceLocation handle, ResourceLocation highlighted,
            ResourceLocation disabled) {
        replace(Skin.sprite("slider"), track);
        replace(Skin.sprite("slider_handle"), handle);
        replace(Skin.sprite("slider_handle_highlighted"), highlighted);
        replace(Skin.sprite("slider_handle_disabled"), disabled);
        return this;
    }

    /**
     * Replaces the frame of text fields and text areas.
     *
     * @param normal the frame
     * @param focused the frame while it is typed in
     * @return this builder
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder textField(ResourceLocation normal, ResourceLocation focused) {
        replace(Skin.sprite("text_field"), normal);
        replace(Skin.sprite("text_field_focused"), focused);
        return this;
    }

    /**
     * Sets the colors of what is in text fields and text areas, which are white and gray otherwise.
     *
     * @param rgb the color of the text, as {@code 0xRRGGBB}
     * @param hintRgb the color of the hint
     * @return this builder
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder textFieldText(int rgb, int hintRgb) {
        inks.put(Skin.sprite("text_field"), inksOf(rgb, hintRgb));
        return this;
    }

    /**
     * Replaces the sprites of dropdown menus.
     *
     * @param field the closed field
     * @param list the background of the open list
     * @param closedArrow the arrow while the list is closed, shown 5 by 5 GUI units
     * @param openArrow the arrow while the list is open, shown 5 by 5 GUI units
     * @return this builder
     */
    @Contract(value = "_, _, _, _ -> this", mutates = "this")
    public ImGuiThemeBuilder dropdown(ResourceLocation field, ResourceLocation list, ResourceLocation closedArrow,
            ResourceLocation openArrow) {
        replace(Skin.sprite("dropdown_choice"), field);
        replace(Skin.sprite("dropdown_selector"), list);
        replace(Skin.sprite("dropdown1"), closedArrow);
        replace(Skin.sprite("dropdown2"), openArrow);
        return this;
    }

    /**
     * Sets the colors of dropdown menus, which are dark text and a gray highlight otherwise.
     *
     * @param rgb the color of the text and bullets, as {@code 0xRRGGBB}
     * @param hoveredRgb the color behind the entry under the mouse
     * @return this builder
     */
    @Contract(value = "_, _ -> this", mutates = "this")
    public ImGuiThemeBuilder dropdownText(int rgb, int hoveredRgb) {
        inks.put(Skin.sprite("dropdown_choice"), inksOf(rgb, hoveredRgb));
        return this;
    }

    /**
     * Replaces the background of item slots, shown 18 by 18 GUI units.
     *
     * @param sprite the background
     * @return this builder
     */
    @Contract(value = "_ -> this", mutates = "this")
    public ImGuiThemeBuilder itemSlot(ResourceLocation sprite) {
        replace(Skin.sprite("item_slot"), sprite);
        return this;
    }

    /**
     * {@return the theme as set up so far; changing the builder afterwards does not change it}
     */
    @Contract(value = "-> new", pure = true)
    public ImGuiTheme build() {
        Map<ResourceLocation, Map<Integer, Integer>> panels = new HashMap<>();
        panelColors.forEach((panel, own) -> panels.put(panel, Map.copyOf(own)));
        ThemeLook look =
                new ThemeLook(Map.copyOf(sprites), Map.copyOf(inks), Map.copyOf(panels), Set.copyOf(colors.keySet()),
                        Map.copyOf(sounds));

        return CustomTheme.of(base, List.copyOf(colors.values()), List.copyOf(values.values()), look);
    }

    private static void requireColor(int imGuiCol) {
        if (imGuiCol < 0 || imGuiCol >= ImGuiCol.COUNT) {
            throw new IllegalArgumentException("Not an ImGuiCol: " + imGuiCol);
        }
    }

    private void replace(ResourceLocation original, ResourceLocation replacement) {
        sprites.put(original, Objects.requireNonNull(replacement, "sprite"));
    }

    private static ThemeLook.Inks inksOf(int first, int second) {
        return new ThemeLook.Inks(first & Tints.WHITE, second & Tints.WHITE);
    }

    // Dear ImGui crashes the game on a variable given the wrong amount of numbers
    private ImGuiThemeBuilder value(int variable, float x, float y, Arity arity) {
        // The alignment of angled table headers is left out, as not every Dear ImGui build has it
        if (variable < 0 || variable >= ImGuiStyleVar.COUNT || variable == ImGuiStyleVar.TableAngledHeadersTextAlign) {
            throw new IllegalArgumentException("Not a supported ImGuiStyleVar: " + variable);
        }

        boolean takesPair = switch (variable) {
            case ImGuiStyleVar.WindowPadding, ImGuiStyleVar.WindowMinSize, ImGuiStyleVar.WindowTitleAlign,
                    ImGuiStyleVar.FramePadding, ImGuiStyleVar.ItemSpacing, ImGuiStyleVar.ItemInnerSpacing,
                    ImGuiStyleVar.CellPadding, ImGuiStyleVar.ButtonTextAlign, ImGuiStyleVar.SelectableTextAlign,
                    ImGuiStyleVar.SeparatorTextAlign, ImGuiStyleVar.SeparatorTextPadding -> true;
            default -> false;
        };
        boolean pair = arity == Arity.PAIR;

        if (pair != takesPair) {
            throw new IllegalArgumentException(
                    "ImGuiStyleVar " + variable + " takes " + (takesPair ? "two numbers" : "one number"));
        }

        Checks.requireFinite(x, "Style value");
        Checks.requireFinite(y, "Style value");

        boolean length = switch (variable) {
            case ImGuiStyleVar.Alpha, ImGuiStyleVar.DisabledAlpha, ImGuiStyleVar.WindowTitleAlign,
                    ImGuiStyleVar.TableAngledHeadersAngle, ImGuiStyleVar.ButtonTextAlign,
                    ImGuiStyleVar.SelectableTextAlign, ImGuiStyleVar.SeparatorTextAlign -> false;
            default -> true;
        };

        values.put(variable, new CustomTheme.StyleValue(variable, x, y, pair, length));
        return this;
    }
}
