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
    private ClickSounds() {}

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
}
