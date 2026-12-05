package com.macuguita.mod_assembler.impl.text.effect;

import java.util.List;

import com.macuguita.mod_assembler.api.text.TextEffect;
import com.macuguita.mod_assembler.api.text.TextEffectStyle;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;

// Implemented by Style through a mixin, on clients and servers
@ApiStatus.Internal
public interface StyleEffects extends TextEffectStyle {
    // The casts through Object look redundant on older versions, but Style is final on 26.1
    static List<TextEffect> of(Style style) {
        return ((StyleEffects) (Object) style).mod_assembler$effects();
    }

    static Style with(Style style, List<TextEffect> effects) {
        return ((StyleEffects) (Object) style).mod_assembler$withEffects(effects);
    }

    @Override
    default Style mod_assembler$withTextEffects(TextEffect... effects) {
        return mod_assembler$withEffects(List.of(effects));
    }

    @Override
    default List<TextEffect> mod_assembler$textEffects() {
        return mod_assembler$effects();
    }

    List<TextEffect> mod_assembler$effects();

    Style mod_assembler$withEffects(List<TextEffect> effects);

    // Only for a style that was just made and is not shared yet
    void mod_assembler$initEffects(List<TextEffect> effects);
}
