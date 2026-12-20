package com.macuguita.assembler_core.testmod;

import com.macuguita.assembler_core.testmod.screen.MainDemoScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class DemoKey {
    public static final KeyMapping KEY_MAPPING = new KeyMapping(
            "key.assembler_core_testmod.open_demo",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_RSHIFT,
            //? if >=26.1 {
            /*KeyMapping.Category.MISC
            *///?} else {
            "key.categories.misc"
            //?}
    );

    private DemoKey() {}

    public static void tick(Minecraft mc) {
        while (KEY_MAPPING.consumeClick()) {
            Screens.open(new MainDemoScreen());
        }
    }
}
