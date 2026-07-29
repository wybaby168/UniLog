package com.company.platform.logging;

import java.util.Locale;

public enum LoggingMode {
    AUTO,
    LOCAL,
    CONSOLE,
    FILE,
    BOTH;

    public static LoggingMode parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return AUTO;
        }
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public String resourceName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
