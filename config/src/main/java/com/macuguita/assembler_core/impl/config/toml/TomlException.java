package com.macuguita.assembler_core.impl.config.toml;

/**
 * A document that is not valid TOML.
 */
public final class TomlException extends Exception {
    TomlException(String message, int line) {
        super("Line " + line + ": " + message);
    }
}
