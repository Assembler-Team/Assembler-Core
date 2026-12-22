package com.macuguita.assembler_core.impl.config.toml;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

final class Temporals {
    private Temporals() {}

    // java.time leaves out seconds that are zero, which TOML requires
    static String format(Object value) {
        if (value instanceof LocalTime time) return time(time);
        if (value instanceof LocalDateTime dateTime) return dateTime(dateTime);
        if (value instanceof OffsetDateTime dateTime) {
            return dateTime(dateTime.toLocalDateTime()) + dateTime.getOffset().getId();
        }

        return value.toString();
    }

    private static String dateTime(LocalDateTime dateTime) {
        return dateTime.toLocalDate() + "T" + time(dateTime.toLocalTime());
    }

    private static String time(LocalTime time) {
        String formatted = DateTimeFormatter.ISO_LOCAL_TIME.format(time);

        // Five characters are hours and minutes alone
        return formatted.length() == 5 ? formatted + ":00" : formatted;
    }
}
