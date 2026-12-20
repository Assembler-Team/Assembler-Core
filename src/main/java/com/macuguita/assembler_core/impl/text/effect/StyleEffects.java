package com.macuguita.assembler_core.impl.text.effect;

import java.util.List;

import com.macuguita.assembler_core.api.text.TextEffect;
import com.macuguita.assembler_core.api.text.TextEffectStyle;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;

// Implemented by Style through a mixin, on clients and servers
@ApiStatus.Internal
public interface StyleEffects extends TextEffectStyle {
    // The casts through Object look redundant on older versions, but Style is final on 26.1
    static List<TextEffect> of(Style style) {
        return ((StyleEffects) (Object) style).assembler_core$effects();
    }

    static Style with(Style style, List<TextEffect> effects) {
        return ((StyleEffects) (Object) style).assembler_core$withEffects(effects);
    }

    @Override
    default Style assembler_core$withTextEffects(TextEffect... effects) {
        return assembler_core$withEffects(List.of(effects));
    }

    @Override
    default List<TextEffect> assembler_core$textEffects() {
        return assembler_core$effects();
    }

    List<TextEffect> assembler_core$effects();

    Style assembler_core$withEffects(List<TextEffect> effects);
}
