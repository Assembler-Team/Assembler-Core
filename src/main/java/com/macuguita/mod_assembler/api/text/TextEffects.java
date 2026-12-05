package com.macuguita.mod_assembler.api.text;

import com.macuguita.mod_assembler.impl.text.effect.TextEffectImpl;

/**
 * The effects that come with the library. Resource packs can replace each one, in
 * {@code assets/mod_assembler/text_effects/}. The values they take are named in the files there; for example
 * {@code WAVE.withValue("SPEED", 2.0F)} or {@code GRADIENT.withColor("FROM", 0x00FF00)}.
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
