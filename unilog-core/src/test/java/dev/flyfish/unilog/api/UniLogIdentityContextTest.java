/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifies the deliberately minimal and bounded identity-provider transport projection. */
class UniLogIdentityContextTest {
    @Test
    void exposesOnlySafeRequestMetadata() {
        UniLogIdentityContext context = new UniLogIdentityContext(
            "request-12345678",
            "POST",
            "/orders/42",
            "U-100",
            "203.0.113.10"
        );

        assertEquals("request-12345678", context.getRequestId());
        assertEquals("POST", context.getMethod());
        assertEquals("/orders/42", context.getPath());
        assertEquals("U-100", context.getPrincipalName());
        assertEquals("203.0.113.10", context.getClientAddress());
    }

    @Test
    void rejectsMultilineMetadata() {
        assertThrows(IllegalArgumentException.class, () -> new UniLogIdentityContext(
            "request-12345678",
            "GET",
            "/orders\nforged",
            null,
            "203.0.113.10"
        ));
    }
}
