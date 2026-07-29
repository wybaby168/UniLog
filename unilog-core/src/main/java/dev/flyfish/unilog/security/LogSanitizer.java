/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import dev.flyfish.unilog.api.LogFields;

import java.util.Map;

/**
 * Strategy for converting structured log fields into bounded, single-line, safe strings.
 *
 * <p>Implementations must not invoke arbitrary application object serialization. They should remain
 * deterministic and thread-safe because one instance is shared by application loggers.</p>
 */
public interface LogSanitizer {
    /**
     * Sanitizes caller-controlled application fields.
     *
     * @param fields governed application fields; {@code null} is treated as empty
     * @return insertion-ordered sanitized values
     */
    Map<String, String> sanitize(LogFields fields);

    /**
     * Sanitizes framework-controlled fields such as HTTP and audit metadata.
     *
     * @param fields framework field map; {@code null} is treated as empty
     * @return insertion-ordered sanitized values
     */
    Map<String, String> sanitizeSystemFields(Map<String, ?> fields);

    /**
     * Converts free text to a bounded single physical line.
     *
     * @param value free text
     * @return sanitized text
     */
    String sanitizeText(String value);

    /**
     * Sanitizes one value according to its field name and supported scalar type.
     *
     * @param key field name used for secret classification
     * @param value field value
     * @return safe string representation
     */
    String sanitizeValue(String key, Object value);

    /**
     * Determines whether a field name is classified as secret-bearing.
     *
     * @param key field name
     * @return {@code true} when the value must be replaced by a redaction marker
     */
    boolean isSensitiveKey(String key);
}
