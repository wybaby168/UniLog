/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.security.DefaultLogSanitizer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies append-only sink delivery, normalized fields, and failure propagation. */
class AuditLoggerTest {
    @Test
    void appendsSanitizedRecordWithStableIdentity() {
        CapturingSink sink = new CapturingSink();
        AuditLogger logger = new AuditLogger(new DefaultLogSanitizer(), sink);
        assertTrue(logger.isAppendOnlySinkConfigured());
        AuditContext context = AuditContext.builder("admin", "A-100")
            .sourceAddress("203.0.113.10")
            .sessionId("high-entropy-session-value")
            .build();
        AuditEvent event = AuditEvent.builder("permission.granted")
            .category("iam")
            .outcome(LogOutcome.SUCCESS)
            .context(context)
            .target("role", "finance-reader")
            .description("Grant finance-reader role")
            .build();

        logger.log(event);

        assertNotNull(sink.record);
        assertEquals(event.getEventId(), sink.record.getEventId());
        assertEquals(event.getOccurredAt(), sink.record.getOccurredAt());
        assertEquals(event.getOccurredAt().toString(),
            sink.record.asMap().get("event.created"));
        assertEquals("success", sink.record.asMap().get("event.outcome"));
        assertEquals("A-100", sink.record.asMap().get("user.id"));
        assertEquals("203.0.113.10", sink.record.asMap().get("client.address"));
        assertEquals("Grant finance-reader role",
            sink.record.asMap().get("audit.description"));
        assertNotNull(sink.record.asMap().get("@timestamp"));
        assertThrows(UnsupportedOperationException.class,
            () -> sink.record.asMap().put("event.id", "forged"));
    }

    @Test
    void propagatesAppendFailureForFailClosedCallers() {
        AuditLogger logger = new AuditLogger(new DefaultLogSanitizer(),
            new AppendOnlyAuditSink() {
                @Override
                public void append(AuditRecord record) {
                    throw new IllegalStateException("immutable store unavailable");
                }
            });

        assertThrows(IllegalStateException.class, () -> logger.log(
            AuditEvent.builder("authentication.failed")
                .category("authentication")
                .type("denied")
                .outcome(LogOutcome.FAILURE)
                .actor("user", "U-100")
                .description("Authentication failed")
                .build()
        ));
    }

    private static final class CapturingSink implements AppendOnlyAuditSink {
        private AuditRecord record;

        @Override
        public void append(AuditRecord record) {
            this.record = record;
        }
    }
}
