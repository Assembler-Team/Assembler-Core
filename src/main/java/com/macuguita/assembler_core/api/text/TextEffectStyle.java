package com.macuguita.assembler_core.api.text;

import java.util.List;

import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * What the library adds to Minecraft's {@link Style}. Every style implements it: mods built with Fabric Loom or
 * ModDevGradle (Forge/NeoForge) see these methods on {@code Style} itself, through the library's interface injection
 * data. Others can use the static methods of {@link TextEffect}, which do the same.
 *
 * <p>Usage:
 * <pre>
 * Style style = Style.EMPTY.assembler_core$withTextEffects(TextEffects.WAVE)
 * </pre>
 */
// The methods need bodies: on a class that is not abstract, Java does not look for abstract methods of its interfaces
@ApiStatus.NonExtendable
public interface TextEffectStyle {
    /**
     * {@return a style with these effects in place of any this one had}
     *
     * @param effects the effects, in the order they run; none removes them
     */
    @Contract(pure = true)
    default Style assembler_core$withTextEffects(TextEffect... effects) {
        throw new AssertionError("Implemented by a mixin");
    }

    /**
     * {@return the effects of this style}
     */
    @Contract(pure = true)
    default List<TextEffect> assembler_core$textEffects() {
        throw new AssertionError("Implemented by a mixin");
    }
}
