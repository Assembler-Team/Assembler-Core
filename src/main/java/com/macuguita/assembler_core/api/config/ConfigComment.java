package com.macuguita.assembler_core.api.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Describes a setting or category: written above it in the file, and shown as its tooltip on the config screen unless
 * there is a translation.
 *
 * @see AssemblerConfigs
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigComment {
    /**
     * @return the lines of the description
     */
    String[] value();
}
