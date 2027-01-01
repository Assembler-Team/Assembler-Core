package com.macuguita.assembler_core.impl.config;

import java.util.List;

/**
 * A setting or category of a config class.
 */
public interface ConfigNode {
    /** The name of the field. */
    String name();

    /** The names of the fields leading to this one, joined with dots. */
    String path();

    /** What the file calls it: the name of the field, unless the class gives another. */
    String key();

    /** The keys leading to this one in the file, joined with dots. */
    String filePath();

    /** The description from the class, empty if it has none. */
    List<String> comment();
}
