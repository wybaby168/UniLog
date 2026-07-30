/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.context.MdcScope;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifies safe actor, source-address, and pseudonymous session context handling. */
class AuditContextTest {
    @Test
    void hashesRawSessionAndNeverRetainsIt() {
        String rawSession = "high-entropy-session-value";
        AuditContext context = AuditContext.builder("user", "U-100")
            .sourceAddress("203.0.113.10")
            .sessionId(rawSession)
            .build();

        assertFalse(context.getSessionReference().contains(rawSession));
        assertEquals(71, context.getSessionReference().length());
    }

    @Test
    void opensAndRestoresSafeMdcScope() {
        MDC.put("user.id", "previous-user");
        AuditContext context = AuditContext.builder("user", "U-100")
            .sourceAddress("203.0.113.10")
            .sessionId("high-entropy-session-value")
            .build();

        try (MdcScope ignored = context.openScope()) {
            assertEquals("U-100", MDC.get("user.id"));
            assertEquals("203.0.113.10", MDC.get("client.address"));
            assertEquals(context.getSessionReference(), MDC.get("session.reference"));
        } finally {
            assertEquals("previous-user", MDC.get("user.id"));
            MDC.clear();
        }
    }

    @Test
    void rejectsRawSessionReferencesAndMultilineSources() {
        assertThrows(IllegalArgumentException.class,
            () -> AuditContext.builder("user", "U-100")
                .sessionReference("raw-session-value")
                .build());
        assertThrows(IllegalArgumentException.class,
            () -> AuditContext.builder("user", "U-100")
                .sourceAddress("203.0.113.10\nforged")
                .build());
    }
}
