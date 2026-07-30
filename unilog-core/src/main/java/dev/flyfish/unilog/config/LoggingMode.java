/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.config;

import java.util.Locale;

/** Supported output topology for local, console, file, and migration deployments. */
public enum LoggingMode {
    /** Select local text for development/test profiles and JSON console output otherwise. */
    AUTO,
    /** Human-readable console output for local development only. */
    LOCAL,
    /** ECS NDJSON on standard output; recommended for containers. */
    CONSOLE,
    /** ECS NDJSON in application-managed rolling files. */
    FILE,
    /** ECS NDJSON on both standard output and rolling files during migration. */
    BOTH;

    /**
     * Parses a case-insensitive configuration value.
     *
     * @param value configured value; blank selects {@link #AUTO}
     * @return parsed mode
     * @throws IllegalArgumentException when the value is unsupported
     */
    public static LoggingMode parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return AUTO;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                "Unsupported logging mode '" + value + "'; use auto, local, console, file, or both",
                ex
            );
        }
    }

    /**
     * Returns the classpath resource stem used by backend configuration files.
     *
     * @return lowercase resource name
     */
    public String resourceName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Returns whether this resolved mode emits structured production output.
     *
     * @return {@code false} only for {@link #LOCAL}
     */
    public boolean isStructuredOutput() {
        return this != LOCAL && this != AUTO;
    }
}
