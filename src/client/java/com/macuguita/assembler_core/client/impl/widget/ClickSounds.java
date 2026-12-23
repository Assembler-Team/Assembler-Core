package com.macuguita.assembler_core.client.impl.widget;

import com.macuguita.assembler_core.client.impl.theme.ThemeLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.ApiStatus;
//? if >=26.4 {
/*import net.minecraft.core.Holder;
*///?}

/**
 * The sound a theme gives to clicking a textured widget.
 */
@ApiStatus.Internal
final class ClickSounds {
    // The library's own sounds, defined in its sounds.json, so that resource packs can change them
    private static final SoundEvent SLIDER_TICK = event("ui.slider.tick");
    private static final SoundEvent SWITCH_ON = event("ui.switch.on");
    private static final SoundEvent SWITCH_OFF = event("ui.switch.off");
    // A lever's click, higher when turned on, like Minecraft's levers
    private static final float SWITCH_ON_PITCH = 0.8F;
    private static final float SWITCH_OFF_PITCH = 0.65F;
    // A slider ticks from this pitch at its left end to that at its right end
    private static final float TICK_LOW_PITCH = 0.5F;
    private static final float TICK_HIGH_PITCH = 2.0F;

    private ClickSounds() {}

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("assembler_core", path));
    }

    // Themes without a click sound make the switches and sliders silent too
    static void playSwitch(boolean on) {
        if (ThemeLook.clickSound(ThemeLook.ANY_WIDGET).isEmpty()) return;

        Minecraft.getInstance().getSoundManager()
                .play(instance(on ? SWITCH_ON : SWITCH_OFF, on ? SWITCH_ON_PITCH : SWITCH_OFF_PITCH));
    }

    /** @param share where the slider is, from 0 at its left end to 1 at its right end */
    static void playTick(float share) {
        if (ThemeLook.clickSound(ThemeLook.ANY_WIDGET).isEmpty()) return;

        float pitch = TICK_LOW_PITCH + (TICK_HIGH_PITCH - TICK_LOW_PITCH) * Math.min(1.0F, Math.max(0.0F, share));
        Minecraft.getInstance().getSoundManager().play(instance(SLIDER_TICK, pitch));
    }

    static void play(ResourceLocation style) {
        ThemeLook.clickSound(style)
                .ifPresent(sound -> Minecraft.getInstance().getSoundManager().play(instance(sound)));
    }

    // At the pitch and volume of Minecraft's own button clicks
    private static SimpleSoundInstance instance(SoundEvent sound) {
        //? if >=26.4 {
        /*return SimpleSoundInstance.forUI(Holder.direct(sound), 1.0F, 0.25F);
        *///?} else {
        return SimpleSoundInstance.forUI(sound, 1.0F);
        //?}
    }

    // At the volume of Minecraft's own button clicks; the sounds.json sets how loud each sound is beyond that
    private static SimpleSoundInstance instance(SoundEvent sound, float pitch) {
        //? if >=26.4 {
        /*return SimpleSoundInstance.forUI(Holder.direct(sound), pitch, 0.25F);
        *///?} else {
        return SimpleSoundInstance.forUI(sound, pitch, 0.25F);
        //?}
    }
}
