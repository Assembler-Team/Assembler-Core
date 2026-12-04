package com.macuguita.mod_assembler.client.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import com.macuguita.mod_assembler.client.impl.text.effect.StyleEffects;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

//? if >=26.1 {
/*import net.minecraft.network.chat.FontDescription;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

// Styles are immutable and copied on every change, so each method making a copy has to carry the effects over
@Mixin(Style.class)
class StyleMixin implements StyleEffects {
    @Shadow @Final @Nullable TextColor color;
    @Shadow @Final @Nullable Boolean bold;
    @Shadow @Final @Nullable Boolean italic;
    @Shadow @Final @Nullable Boolean underlined;
    @Shadow @Final @Nullable Boolean strikethrough;
    @Shadow @Final @Nullable Boolean obfuscated;
    @Shadow @Final @Nullable ClickEvent clickEvent;
    @Shadow @Final @Nullable HoverEvent hoverEvent;
    @Shadow @Final @Nullable String insertion;
    //? if >=26.1 {
    /*@Shadow @Final @Nullable Integer shadowColor;
    @Shadow @Final @Nullable FontDescription font;
    *///?} else {
    @Shadow @Final @Nullable ResourceLocation font;
    //?}

    @Unique
    private List<ImGuiTextEffect> mod_assembler$effects = List.of();

    @Override
    public List<ImGuiTextEffect> mod_assembler$effects() {
        return mod_assembler$effects;
    }

    @Override
    public void mod_assembler$initEffects(List<ImGuiTextEffect> effects) {
        mod_assembler$effects = effects;
    }

    @Override
    public Style mod_assembler$withEffects(List<ImGuiTextEffect> effects) {
        if (effects.equals(mod_assembler$effects)) return (Style) (Object) this;

        //? if >=26.1 {
        /*Style copy = StyleAccessor.mod_assembler$create(color, shadowColor, bold, italic, underlined, strikethrough,
                obfuscated, clickEvent, hoverEvent, insertion, font);
        *///?} else {
        Style copy = StyleAccessor.mod_assembler$create(color, bold, italic, underlined, strikethrough, obfuscated,
                clickEvent, hoverEvent, insertion, font);
        //?}
        ((StyleEffects) (Object) copy).mod_assembler$initEffects(List.copyOf(effects));

        return copy.equals(Style.EMPTY) ? Style.EMPTY : copy;
    }

    @ModifyReturnValue(
            method = {
                "withColor*", "withBold", "withItalic", "withUnderlined", "withStrikethrough", "withObfuscated",
                "withClickEvent", "withHoverEvent", "withInsertion", "withFont", "applyFormat", "applyLegacyFormat",
                "applyFormats"
            },
            at = @At("RETURN"))
    private Style mod_assembler$keepEffects(Style result) {
        if (mod_assembler$effects.isEmpty() || result == (Object) this) return result;

        return StyleEffects.with(result, mod_assembler$effects);
    }

    //? if >=26.1 {
    /*@ModifyReturnValue(method = "withShadowColor", at = @At("RETURN"))
    private Style mod_assembler$keepEffectsWithShadow(Style result) {
        return mod_assembler$keepEffects(result);
    }
    *///?}

    @ModifyReturnValue(method = "applyTo", at = @At("RETURN"))
    private Style mod_assembler$inheritEffects(Style result, @Local(argsOnly = true) Style parent) {
        List<ImGuiTextEffect> effects =
                mod_assembler$effects.isEmpty() ? StyleEffects.of(parent) : mod_assembler$effects;

        return effects.isEmpty() ? result : StyleEffects.with(result, effects);
    }

    @ModifyReturnValue(method = "equals", at = @At("RETURN"))
    private boolean mod_assembler$compareEffects(boolean equal, @Local(argsOnly = true) Object other) {
        return equal && (other == this || mod_assembler$effects.equals(((StyleEffects) other).mod_assembler$effects()));
    }

    @ModifyReturnValue(method = "hashCode", at = @At("RETURN"))
    private int mod_assembler$hashEffects(int hash) {
        return mod_assembler$effects.isEmpty() ? hash : 31 * hash + mod_assembler$effects.hashCode();
    }
}
