package com.macuguita.assembler_core.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.impl.text.effect.StyleEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.NullMarked;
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
@NullMarked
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
    private List<TextEffect> assembler_core$effects = List.of();

    @Override
    public List<TextEffect> assembler_core$effects() {
        return assembler_core$effects;
    }

    @Override
    public Style assembler_core$withEffects(List<TextEffect> effects) {
        if (effects.equals(assembler_core$effects)) return (Style) (Object) this;

        //? if >=26.1 {
        /*Style copy = StyleAccessor.assembler_core$create(color, shadowColor, bold, italic, underlined, strikethrough,
                obfuscated, clickEvent, hoverEvent, insertion, font);
        *///?} else {
        Style copy = StyleAccessor.assembler_core$create(color, bold, italic, underlined, strikethrough, obfuscated,
                clickEvent, hoverEvent, insertion, font);
        //?}
        ((StyleMixin) (Object) copy).assembler_core$effects = List.copyOf(effects);

        return copy.equals(Style.EMPTY) ? Style.EMPTY : copy;
    }

    @ModifyReturnValue(
            method = {
                "withColor*", "withBold", "withItalic", "withUnderlined", "withStrikethrough", "withObfuscated",
                "withClickEvent", "withHoverEvent", "withInsertion", "withFont"
            },
            at = @At("RETURN"))
    private Style assembler_core$keepEffects(Style result) {
        if (assembler_core$effects.isEmpty() || result == (Object) this) return result;

        return StyleEffects.with(result, assembler_core$effects);
    }

    @ModifyReturnValue(method = {"applyFormat", "applyLegacyFormat"}, at = @At("RETURN"))
    private Style assembler_core$keepEffectsOnFormat(Style result, @Local(argsOnly = true) ChatFormatting formatting) {
        if (formatting == ChatFormatting.RESET) return result;

        return assembler_core$keepEffects(result);
    }

    @ModifyReturnValue(method = "applyFormats", at = @At("RETURN"))
    private Style assembler_core$keepEffectsOnFormats(Style result, @Local(argsOnly = true) ChatFormatting... formats) {
        for (ChatFormatting formatting : formats) {
            if (formatting == ChatFormatting.RESET) return result;
        }

        return assembler_core$keepEffects(result);
    }

    //? if >=26.1 {
    /*@ModifyReturnValue(method = "withShadowColor", at = @At("RETURN"))
    private Style assembler_core$keepEffectsWithShadow(Style result) {
        return assembler_core$keepEffects(result);
    }
    *///?}

    @ModifyReturnValue(method = "applyTo", at = @At("RETURN"))
    private Style assembler_core$inheritEffects(Style result, @Local(argsOnly = true) Style parent) {
        List<TextEffect> effects =
                assembler_core$effects.isEmpty() ? StyleEffects.of(parent) : assembler_core$effects;

        return effects.isEmpty() ? result : StyleEffects.with(result, effects);
    }

    @ModifyReturnValue(method = "equals", at = @At("RETURN"))
    private boolean assembler_core$compareEffects(boolean equal, @Local(argsOnly = true) @Nullable Object other) {
        return equal && (other == this || other instanceof StyleEffects effects
                && assembler_core$effects.equals(effects.assembler_core$effects()));
    }

    @ModifyReturnValue(method = "hashCode", at = @At("RETURN"))
    private int assembler_core$hashEffects(int hash) {
        return assembler_core$effects.isEmpty() ? hash : 31 * hash + assembler_core$effects.hashCode();
    }
}
