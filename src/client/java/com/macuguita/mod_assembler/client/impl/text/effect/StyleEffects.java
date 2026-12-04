package com.macuguita.mod_assembler.client.impl.text.effect;

import java.util.List;

import com.macuguita.mod_assembler.client.api.render.ImGuiStyle;
import com.macuguita.mod_assembler.client.api.render.ImGuiTextEffect;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;

// Implemented by Style through a mixin
@ApiStatus.Internal
public interface StyleEffects extends ImGuiStyle {
    // The casts through Object look redundant on older versions, but Style is final on 26.1
    static List<ImGuiTextEffect> of(Style style) {
        return ((StyleEffects) (Object) style).mod_assembler$effects();
    }

    static Style with(Style style, List<ImGuiTextEffect> effects) {
        return ((StyleEffects) (Object) style).mod_assembler$withEffects(effects);
    }

    @Override
    default Style mod_assembler$withTextEffects(ImGuiTextEffect... effects) {
        return mod_assembler$withEffects(List.of(effects));
    }

    @Override
    default List<ImGuiTextEffect> mod_assembler$textEffects() {
        return mod_assembler$effects();
    }

    List<ImGuiTextEffect> mod_assembler$effects();

    Style mod_assembler$withEffects(List<ImGuiTextEffect> effects);

    // Only for a style that was just made and is not shared yet
    void mod_assembler$initEffects(List<ImGuiTextEffect> effects);
}
