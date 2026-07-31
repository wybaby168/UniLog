/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Static logger entry point for Lombok {@code @CustomLog} and non-Spring application code.
 *
 * <p>The Spring-managed {@link StructuredLoggerFactory} remains preferable when an application
 * replaces the sanitizer. This entry point intentionally uses UniLog's production default
 * sanitizer so annotation-generated loggers remain deterministic and backend-neutral.</p>
 */
public final class UniLogs {
    private static final StructuredLoggerFactory DEFAULT_FACTORY = new StructuredLoggerFactory();

    private UniLogs() {
    }

    /**
     * Creates a structured logger named after its owning type.
     *
     * @param type owning application type
     * @return structured logger
     */
    public static StructuredLogger getLogger(Class<?> type) {
        return DEFAULT_FACTORY.getLogger(type);
    }

    /**
     * Creates a structured logger with an explicit topic/name.
     *
     * @param name nonblank logger name
     * @return structured logger
     */
    public static StructuredLogger getLogger(String name) {
        return DEFAULT_FACTORY.getLogger(name);
    }
}
