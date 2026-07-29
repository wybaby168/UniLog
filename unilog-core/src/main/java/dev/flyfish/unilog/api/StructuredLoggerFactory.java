/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.security.DefaultLogSanitizer;
import dev.flyfish.unilog.security.LogSanitizer;

import org.slf4j.LoggerFactory;

/**
 * Creates structured loggers that share one immutable sanitization strategy.
 *
 * <p>The factory is registered as a singleton by Spring Boot auto-configuration. Application
 * services normally request one logger during construction and retain it for the service lifetime.</p>
 */
public final class StructuredLoggerFactory {
    private final LogSanitizer sanitizer;

    /** Creates a factory using the production default sanitizer. */
    public StructuredLoggerFactory() {
        this(new DefaultLogSanitizer());
    }

    /**
     * Creates a factory using an explicitly supplied sanitization strategy.
     *
     * @param sanitizer field sanitization strategy
     * @throws IllegalArgumentException when the sanitizer is {@code null}
     */
    public StructuredLoggerFactory(LogSanitizer sanitizer) {
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        this.sanitizer = sanitizer;
    }

    /**
     * Creates a logger named after a class.
     *
     * @param type owning application type
     * @return structured logger
     * @throws IllegalArgumentException when the type is {@code null}
     */
    public StructuredLogger getLogger(Class<?> type) {
        if (type == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        return new StructuredLogger(LoggerFactory.getLogger(type), sanitizer);
    }

    /**
     * Creates a logger with an explicit SLF4J name.
     *
     * @param name nonblank logger name
     * @return structured logger
     * @throws IllegalArgumentException when the name is blank
     */
    public StructuredLogger getLogger(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return new StructuredLogger(LoggerFactory.getLogger(name.trim()), sanitizer);
    }
}
