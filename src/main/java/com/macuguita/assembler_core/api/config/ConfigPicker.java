package com.macuguita.assembler_core.api.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Lets the config screen choose a {@link String} setting, or the strings of a list, with one of Assembler Core's
 * pickers. The setting holds the identifier of what was chosen, such as {@code minecraft:stone}. It can still be typed.
 *
 * <p>Picking items and blocks needs an open world.
 *
 * @see AssemblerConfigs
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigPicker {
    /**
     * @return what is chosen
     */
    Type value();

    /** What a picker chooses. */
    enum Type {
        ITEM, BLOCK, SOUND, PARTICLE
    }
}
