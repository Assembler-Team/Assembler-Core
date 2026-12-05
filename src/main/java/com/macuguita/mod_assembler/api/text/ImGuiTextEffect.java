package com.macuguita.mod_assembler.api.text;

import java.util.List;
import java.util.Objects;

import com.macuguita.mod_assembler.impl.text.effect.ImGuiTextEffectImpl;
import com.macuguita.mod_assembler.impl.text.effect.StyleEffects;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * A shader effect on text drawn by Minecraft, carried by the {@link Style} of a component. It shows wherever Minecraft
 * draws the text with its font, including {@code ImGuiText}.
 *
 * <p>Components are saved and sent with their effects, as {@code mod_assembler:effects} next to {@code color} and the
 * like, so commands can give them too:
 * <pre>
 * {"text": "Hello", "mod_assembler:effects": ["mod_assembler:wave",
 *         {"id": "mod_assembler:gradient", "colors": {"FROM": "#00FF00"}}]}
 * </pre>
 * This needs the library on the server, which is optional: without it, effects only exist where a client's own code puts
 * them. Clients without the library show the text plain.
 *
 * <p>Usage:
 * <pre>
 * Style style = ImGuiTextEffect.apply(Style.EMPTY, ImGuiTextEffects.WAVE, ImGuiTextEffects.RAINBOW)
 * Component.literal("Hello").setStyle(style)
 * </pre>
 *
 * <p>An effect is a piece of GLSL in {@code assets/<namespace>/text_effects/<path>.glsl}, which any resource pack can
 * provide. It runs for each pixel of a letter and of the two font pixels around it, and defines either or both of
 * {@code void shapeGlyph(inout Glyph glyph)}, which moves or distorts the letter, and
 * {@code void colorGlyph(inout Glyph glyph, inout vec4 color)}, which changes colors.
 * {@code assets/mod_assembler/shaders/text/library.glsl} describes {@code Glyph} and has ready-made functions. The shapes
 * of all effects of a style apply before their colors, each in order. Other functions an effect file defines need names
 * no other effect uses.
 *
 * <p>Only upright text, as on screens and the HUD, has room around its letters; text turned in the world keeps to the
 * space of each letter.
 */
@ApiStatus.NonExtendable
public interface ImGuiTextEffect {
    /**
     * Refers to an effect of a resource pack or mod.
     *
     * @param id the effect, read from {@code assets/<namespace>/text_effects/<path>.glsl}
     * @return the effect
     */
    static ImGuiTextEffect of(ResourceLocation id) {
        Objects.requireNonNull(id, "id");

        return ImGuiTextEffectImpl.create(id);
    }

    /**
     * {@return the style with these effects in place of any it had}
     *
     * @param style the style
     * @param effects the effects, in the order they run; none removes them
     */
    static Style apply(Style style, ImGuiTextEffect... effects) {
        Objects.requireNonNull(style, "style");

        return StyleEffects.with(style, List.of(effects));
    }

    /**
     * {@return the effects of a style}
     *
     * @param style the style
     */
    static List<ImGuiTextEffect> effectsOf(Style style) {
        Objects.requireNonNull(style, "style");

        return StyleEffects.of(style);
    }

    /**
     * {@return the effect that was referred to}
     */
    ResourceLocation id();

    /**
     * {@return a copy with a number the effect file reads, defined for it as a GLSL macro}
     *
     * @param name the macro, in capitals, digits and underscores
     * @param value the number
     * @throws IllegalArgumentException if the name is not of that form, or the number is not finite
     */
    ImGuiTextEffect withValue(String name, float value);

    /**
     * Like {@link #withValue} for a color, defined as a {@code vec3}.
     *
     * @param name the macro, in capitals, digits and underscores
     * @param rgb the color as {@code 0xRRGGBB}
     * @return the copy
     * @throws IllegalArgumentException if the name is not of that form
     */
    ImGuiTextEffect withColor(String name, int rgb);
}
