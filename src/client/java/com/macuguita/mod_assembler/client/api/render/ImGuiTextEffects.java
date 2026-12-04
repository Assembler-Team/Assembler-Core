package com.macuguita.mod_assembler.client.api.render;

import com.macuguita.mod_assembler.client.impl.text.effect.ImGuiTextEffectImpl;

/**
 * The effects that come with the library. Resource packs can replace each one, in
 * {@code assets/mod_assembler/text_effects/}. The values they take are named in the files there; for example
 * {@code WAVE.withValue("SPEED", 2.0F)} or {@code GRADIENT.withColor("FROM", 0x00FF00)}.
 */
public final class ImGuiTextEffects {
    public static final ImGuiTextEffect SHAKE = ImGuiTextEffectImpl.builtin("shake");
    public static final ImGuiTextEffect WAVE = ImGuiTextEffectImpl.builtin("wave");
    public static final ImGuiTextEffect GROW = ImGuiTextEffectImpl.builtin("grow");
    public static final ImGuiTextEffect RAINBOW = ImGuiTextEffectImpl.builtin("rainbow");
    public static final ImGuiTextEffect GRADIENT = ImGuiTextEffectImpl.builtin("gradient");
    public static final ImGuiTextEffect OUTLINE = ImGuiTextEffectImpl.builtin("outline");
    public static final ImGuiTextEffect GLOW = ImGuiTextEffectImpl.builtin("glow");
    public static final ImGuiTextEffect FADE = ImGuiTextEffectImpl.builtin("fade");
    public static final ImGuiTextEffect BLINK = ImGuiTextEffectImpl.builtin("blink");
    public static final ImGuiTextEffect VERTICAL_SHADOW = ImGuiTextEffectImpl.builtin("vertical_shadow");

    private ImGuiTextEffects() {}
}
