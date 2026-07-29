package com.company.platform.logging;

import java.util.Locale;

public enum LoggingBackend {
    AUTO,
    LOGBACK,
    LOG4J2;

    public static LoggingBackend parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return AUTO;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        if ("LOG4J".equals(normalized)) {
            return LOG4J2;
        }
        return valueOf(normalized);
    }
}
