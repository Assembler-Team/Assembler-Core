package com.macuguita.mod_assembler.client.mixin;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

@Mixin(Style.class)
public interface StyleAccessor {
    //? if >=26.1 {
    /*@Invoker("<init>")
    static Style mod_assembler$create(@Nullable TextColor color, @Nullable Integer shadowColor, @Nullable Boolean bold,
            @Nullable Boolean italic, @Nullable Boolean underlined, @Nullable Boolean strikethrough,
            @Nullable Boolean obfuscated, @Nullable ClickEvent clickEvent, @Nullable HoverEvent hoverEvent,
            @Nullable String insertion, @Nullable FontDescription font) {
        throw new AssertionError();
    }
    *///?} else {
    @Invoker("<init>")
    static Style mod_assembler$create(@Nullable TextColor color, @Nullable Boolean bold, @Nullable Boolean italic,
            @Nullable Boolean underlined, @Nullable Boolean strikethrough, @Nullable Boolean obfuscated,
            @Nullable ClickEvent clickEvent, @Nullable HoverEvent hoverEvent, @Nullable String insertion,
            @Nullable ResourceLocation font) {
        throw new AssertionError();
    }
    //?}
}
