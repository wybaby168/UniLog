/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.config;

import java.util.Locale;

/** Supported physical logging backend selection. */
public enum LoggingBackend {
    /** Detect the single backend present on the runtime class path. */
    AUTO,
    /** Use Logback through the UniLog Logback starter. */
    LOGBACK,
    /** Use Log4j2 through the UniLog Log4j2 starter. */
    LOG4J2;

    /**
     * Parses a case-insensitive backend value.
     *
     * @param value configured value; blank selects {@link #AUTO}
     * @return parsed backend
     * @throws IllegalArgumentException when the value is unsupported
     */
    public static LoggingBackend parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return AUTO;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        if ("LOG4J".equals(normalized)) {
            normalized = "LOG4J2";
        }
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                "Unsupported logging backend '" + value + "'; use auto, logback, or log4j2",
                ex
            );
        }
    }
}
