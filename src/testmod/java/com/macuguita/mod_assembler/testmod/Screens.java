package com.macuguita.mod_assembler.testmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

public final class Screens {
    private Screens() {}

    public static void open(@Nullable Screen screen) {
        //? if >=26.4 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }
}
