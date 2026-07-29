package com.company.platform.logging;

import org.slf4j.LoggerFactory;

public final class StructuredLoggerFactory {
    private final LogSanitizer sanitizer;

    public StructuredLoggerFactory() {
        this(new LogSanitizer());
    }

    public StructuredLoggerFactory(LogSanitizer sanitizer) {
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        this.sanitizer = sanitizer;
    }

    public StructuredLogger getLogger(Class<?> type) {
        return new StructuredLogger(LoggerFactory.getLogger(type), sanitizer);
    }

    public StructuredLogger getLogger(String name) {
        return new StructuredLogger(LoggerFactory.getLogger(name), sanitizer);
    }
}
