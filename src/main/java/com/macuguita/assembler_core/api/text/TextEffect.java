package com.macuguita.assembler_core.api.text;

import java.util.List;
import java.util.Objects;

import com.macuguita.assembler_core.impl.text.effect.StyleEffects;
import com.macuguita.assembler_core.impl.text.effect.TextEffectImpl;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * A shader effect on text drawn by Minecraft, carried by the {@link Style} of a component. It shows wherever Minecraft
 * draws the text with its font, including {@code ImGuiText}.
 *
 * <p>Components are saved and sent with their effects, as {@code assembler_core:effects} next to {@code color} and the
 * like, so commands can give them too:
 * <pre>
 * {"text": "Hello", "assembler_core:effects": ["assembler_core:wave"]}
 * </pre>
 * This needs the library on the server, which is optional: without it, effects only exist where a client's own code puts
 * them. Clients without the library show the text plain.
 *
 * <p>Usage:
 * <pre>
 * Style style = TextEffect.apply(Style.EMPTY, TextEffects.WAVE, TextEffects.RAINBOW)
 * Component.literal("Hello").setStyle(style)
 * </pre>
 *
 * <p>An effect is a piece of GLSL in {@code assets/<namespace>/text_effects/<path>.glsl}, which any resource pack can
 * provide. An effect has no settings: for another speed or color, make an effect of your own from a copy of the file.
 * It runs for each pixel of a letter and of the two font pixels around it, and defines either or both of
 * {@code void shapeGlyph(inout Glyph glyph)}, which moves or distorts the letter, and
 * {@code void colorGlyph(inout Glyph glyph, inout vec4 color)}, which changes colors.
 * {@code assets/assembler_core/shaders/text/library.glsl} describes {@code Glyph} and has ready-made functions. The shapes
 * of all effects of a style apply before their colors, each in order. Other functions an effect file defines need names
 * no other effect uses.
 *
 * <p>Only upright text, as on screens and the HUD, has room around its letters; text turned in the world keeps to the
 * space of each letter.
 */
@ApiStatus.NonExtendable
public interface TextEffect {
    /**
     * Refers to an effect of a resource pack or mod.
     *
     * @param id the effect, read from {@code assets/<namespace>/text_effects/<path>.glsl}
     * @return the effect
     */
    @Contract(value = "_ -> new", pure = true)
    static TextEffect of(ResourceLocation id) {
        Objects.requireNonNull(id, "id");

        return TextEffectImpl.create(id);
    }

    /**
     * {@return the style with these effects in place of any it had}
     *
     * @param style the style
     * @param effects the effects, in the order they run; none removes them
     */
    @Contract(pure = true)
    static Style apply(Style style, TextEffect... effects) {
        Objects.requireNonNull(style, "style");

        return StyleEffects.with(style, List.of(effects));
    }

    /**
     * {@return the effects of a style}
     *
     * @param style the style
     */
    @Contract(pure = true)
    static List<TextEffect> effectsOf(Style style) {
        Objects.requireNonNull(style, "style");

        return StyleEffects.of(style);
    }

    /**
     * {@return the effect that was referred to}
     */
    @Contract(pure = true)
    ResourceLocation id();
}
