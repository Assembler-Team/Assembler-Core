package com.macuguita.assembler_core.api.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The name a setting or category has in the file, instead of that of its field. Useful to write the file in another
 * style, such as {@code notice-distance}, or to rename a field without losing the values players have set.
 *
 * <p>Only the file is affected: translation keys still use the name of the field. Changing the name of a setting that
 * is already in the files of players resets it to its default, as the old name is not looked up.
 *
 * @see AssemblerConfigs
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigName {
    /**
     * @return the name, which cannot be blank or the same as that of another setting of the category. It is a single
     *         key: dots in it do not make a category, and it is quoted in the file if TOML needs that
     */
    String value();
}
