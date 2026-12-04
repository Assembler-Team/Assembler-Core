package com.macuguita.mod_assembler.client.api.render;

import java.util.List;

import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;

/**
 * What the library adds to Minecraft's {@link Style}. Every style implements it: mods built with Fabric Loom see these
 * methods on {@code Style} itself, through the library's class tweaker. Others can use the static methods of
 * {@link ImGuiTextEffect}, which do the same.
 *
 * <p>Usage:
 * <pre>
 * Style style = Style.EMPTY.mod_assembler$withTextEffects(ImGuiTextEffects.WAVE)
 * </pre>
 */
// The methods need bodies: on a class that is not abstract, Java does not look for abstract methods of its interfaces
@ApiStatus.NonExtendable
public interface ImGuiStyle {
    /**
     * {@return a style with these effects in place of any this one had}
     *
     * @param effects the effects, in the order they run; none removes them
     */
    default Style mod_assembler$withTextEffects(ImGuiTextEffect... effects) {
        throw new AssertionError("Implemented by a mixin");
    }

    /**
     * {@return the effects of this style}
     */
    default List<ImGuiTextEffect> mod_assembler$textEffects() {
        throw new AssertionError("Implemented by a mixin");
    }
}
