package com.macuguita.assembler_core.testmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

public final class Screens {
    private Screens() {}

    public static void open(@Nullable Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }
}
