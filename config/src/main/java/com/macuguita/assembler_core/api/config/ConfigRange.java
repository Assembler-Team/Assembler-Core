package com.macuguita.assembler_core.api.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The smallest and largest value of a number, or of each number in a list. The config screen shows a slider, and values
 * outside the range in the file are moved into it.
 *
 * @see AssemblerConfigs
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigRange {
    /**
     * @return the smallest value allowed
     */
    double min();

    /**
     * @return the largest value allowed
     */
    double max();
}
