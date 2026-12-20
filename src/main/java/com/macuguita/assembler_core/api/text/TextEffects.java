package com.macuguita.assembler_core.api.text;

import com.macuguita.assembler_core.impl.text.effect.TextEffectImpl;

/**
 * The effects that come with the library. Resource packs can replace each one, in
 * {@code assets/assembler_core/text_effects/}. The files there are also what to copy for a variation, such as a faster
 * wave or a gradient of other colors, to be referred to with {@link TextEffect#of}.
 */
public final class TextEffects {
    public static final TextEffect SHAKE = TextEffectImpl.builtin("shake");
    public static final TextEffect WAVE = TextEffectImpl.builtin("wave");
    public static final TextEffect GROW = TextEffectImpl.builtin("grow");
    public static final TextEffect RAINBOW = TextEffectImpl.builtin("rainbow");
    public static final TextEffect GRADIENT = TextEffectImpl.builtin("gradient");
    public static final TextEffect OUTLINE = TextEffectImpl.builtin("outline");
    public static final TextEffect GLOW = TextEffectImpl.builtin("glow");
    public static final TextEffect FADE = TextEffectImpl.builtin("fade");
    public static final TextEffect BLINK = TextEffectImpl.builtin("blink");
    public static final TextEffect VERTICAL_SHADOW = TextEffectImpl.builtin("vertical_shadow");

    private TextEffects() {}
}
