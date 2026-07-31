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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifies the immutable inbound access-event contract and its validation boundaries. */
class AccessLogEventTest {
    @Test
    void createsAValidatedCompletionEvent() {
        AuditContext context = AuditContext.builder("admin", "A-100")
            .sessionId("high-entropy-session-value")
            .field("business.tenant.id", "T-200")
            .build();
        AccessLogEvent event = AccessLogEvent.builder()
            .method("POST")
            .path("/orders/42")
            .route("/orders/{id}")
            .status(201)
            .durationNanos(1_500_000L)
            .requestId("request-12345678")
            .traceId("4bf92f3577b34da6a3ce929d0e0e4736")
            .spanId("00f067aa0ba902b7")
            .auditContext(context)
            .requestFailed(false)
            .build();

        assertEquals("POST", event.getMethod());
        assertEquals("/orders/42", event.getPath());
        assertEquals(201, event.getStatus());
        assertEquals(1_500_000L, event.getDurationNanos());
        assertEquals("A-100", event.getUserId());
        assertEquals(context.getSessionReference(), event.getSessionReference());
        assertEquals("T-200", event.getIdentityFields().get("business.tenant.id"));
        assertFalse(event.isRequestFailed());
    }

    @Test
    void rejectsMalformedProtocolDataAndCorrelationIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> AccessLogEvent.builder()
            .method("BAD METHOD")
            .path("/orders")
            .build());
        assertThrows(IllegalArgumentException.class, () -> AccessLogEvent.builder()
            .method("GET")
            .path("orders")
            .build());
        assertThrows(IllegalArgumentException.class, () -> AccessLogEvent.builder()
            .method("GET")
            .path("/orders")
            .status(700)
            .build());
        assertThrows(IllegalArgumentException.class, () -> AccessLogEvent.builder()
            .method("GET")
            .path("/orders")
            .requestId("short")
            .build());
    }
}
