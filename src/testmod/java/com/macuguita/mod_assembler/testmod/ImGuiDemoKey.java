package com.macuguita.mod_assembler.testmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class ImGuiDemoKey {
    public static final KeyMapping KEY_MAPPING = new KeyMapping(
            "key.mod_assembler_testmod.open_demo",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            //? if >=26.1 {
            /*KeyMapping.Category.MISC
            *///?} else {
            "key.categories.misc"
            //?}
    );

    private ImGuiDemoKey() {}

    public static void tick(Minecraft mc) {
        while (KEY_MAPPING.consumeClick()) {
            mc.setScreen(new ImGuiDemoScreen());
        }
    }
}
