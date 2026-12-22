package com.macuguita.assembler_core.api.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an {@code int}, or a list of them, as a color {@code 0xRRGGBB}. The file holds it as {@code "#RRGGBB"} and the
 * config screen edits it with a color picker. There is no alpha channel.
 *
 * @see AssemblerConfigs
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigColor {}
