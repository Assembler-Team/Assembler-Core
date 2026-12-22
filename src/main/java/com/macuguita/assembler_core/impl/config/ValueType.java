package com.macuguita.assembler_core.impl.config;

/**
 * What a setting, or an element of a list, holds.
 */
public enum ValueType {
    BOOLEAN, INTEGER, LONG, FLOAT, DOUBLE, STRING, ENUM, COLOR;

    public boolean isNumber() {
        return this == INTEGER || this == LONG || this == FLOAT || this == DOUBLE;
    }
}
