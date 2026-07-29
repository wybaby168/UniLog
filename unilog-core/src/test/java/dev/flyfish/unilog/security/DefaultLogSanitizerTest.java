/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies bounded output, control-character neutralization, and sensitive-field redaction.
 */

class DefaultLogSanitizerTest {
    @Test
    void removesControlCharactersAndBoundsValues() {
        LogSanitizer sanitizer = new DefaultLogSanitizer(128, 10);
        String result = sanitizer.sanitizeText("a\r\nb\tc");
        assertEquals("a  b c", result);
        assertFalse(result.contains("\n"));
    }

    @Test
    void masksSensitiveKeysWithoutInspectingTheValue() {
        LogSanitizer sanitizer = new DefaultLogSanitizer();
        assertEquals(
            DefaultLogSanitizer.REDACTED,
            sanitizer.sanitizeValue("http.request.header.authorization", "Bearer abc")
        );
        assertEquals(
            DefaultLogSanitizer.REDACTED,
            sanitizer.sanitizeValue("custom.password", "secret")
        );
    }

    @Test
    void removesCredentialsAndQueryDataFromUris() {
        LogSanitizer sanitizer = new DefaultLogSanitizer();

        assertEquals(
            "https://example.test:8443/orders/42",
            sanitizer.sanitizeValue(
                "url.original",
                URI.create("https://user:password@example.test:8443/orders/42?token=secret#fragment")
            )
        );
    }

    @Test
    void neutralizesBidirectionalControlCharacters() {
        LogSanitizer sanitizer = new DefaultLogSanitizer();

        assertEquals("safe text", sanitizer.sanitizeText("safe\u202Etext"));
    }

    @Test
    void neverCallsUnknownObjectToString() {
        Object dangerous = new Object() {
            @Override
            public String toString() {
                throw new AssertionError("must not be called");
            }
        };
        assertTrue(new DefaultLogSanitizer().sanitizeValue("custom.value", dangerous).startsWith("[object:"));
    }
}
