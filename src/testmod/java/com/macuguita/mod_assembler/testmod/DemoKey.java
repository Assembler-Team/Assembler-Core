package com.macuguita.mod_assembler.testmod;

import com.macuguita.mod_assembler.testmod.screen.MainDemoScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//? if <26.4
import org.lwjgl.glfw.GLFW;

public final class DemoKey {
    public static final KeyMapping KEY_MAPPING = new KeyMapping(
            "key.mod_assembler_testmod.open_demo",
            //? if >=26.4 {
            /*InputConstants.Type.KEYBOARD,
            InputConstants.KEY_RSHIFT,
            *///?} else {
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            //?}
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
