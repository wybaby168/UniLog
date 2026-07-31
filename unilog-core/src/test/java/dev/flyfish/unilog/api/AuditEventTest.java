/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
/**
 * Verifies mandatory audit fields, context propagation, and ECS taxonomy validation.
 */

class AuditEventTest {
    @Test
    void requiresActorOutcomeAndDescription() {
        assertThrows(IllegalArgumentException.class,
            () -> AuditEvent.builder("configuration.changed")
                .outcome(LogOutcome.SUCCESS)
                .description("Configuration updated")
                .build());
        assertThrows(IllegalArgumentException.class,
            () -> AuditEvent.builder("configuration.changed")
                .actor("user", "U-100")
                .description("Configuration updated")
                .build());
        assertThrows(IllegalArgumentException.class,
            () -> AuditEvent.builder("configuration.changed")
                .actor("user", "U-100")
                .outcome(LogOutcome.SUCCESS)
                .build());
    }

    @Test
    void usesValidEcsDefaultsAndGeneratesTraceableIdentity() {
        Instant before = Instant.now();
        AuditEvent event = validBuilder("configuration.changed").build();

        assertEquals("configuration", event.getCategory());
        assertEquals("change", event.getType());
        assertNotNull(event.getEventId());
        assertFalse(event.getEventId().isEmpty());
        assertFalse(event.getOccurredAt().isBefore(before));
    }

    @Test
    void appliesStandardActionTaxonomyWithoutRawStrings() {
        AuditEvent event = AuditEvent.builder(StandardAuditAction.PERMISSION_GRANTED)
            .actor(AuditActorType.ADMIN, "A-100")
            .outcome(LogOutcome.SUCCESS)
            .description("Grant role")
            .build();

        assertEquals("permission.granted", event.getAction());
        assertEquals(AuditCategory.IAM.ecsValue(), event.getCategory());
        assertEquals(AuditType.CHANGE.ecsValue(), event.getType());
    }

    @Test
    void everyStandardActionProvidesAValidTaxonomy() {
        for (StandardAuditAction action : StandardAuditAction.values()) {
            AuditEvent event = AuditEvent.builder(action)
                .actor(AuditActorType.SYSTEM, "unilog-test")
                .outcome(LogOutcome.SUCCESS)
                .description("Validate standard action catalog")
                .build();

            assertEquals(action.value(), event.getAction());
            assertEquals(action.category().ecsValue(), event.getCategory());
            assertEquals(action.type().ecsValue(), event.getType());
        }
    }

    @Test
    void appliesSafeAuditContext() {
        AuditContext context = AuditContext.builder("admin", "A-100")
            .sourceAddress("203.0.113.10")
            .sessionId("high-entropy-session-value")
            .field("business.tenant.id", "T-200")
            .build();

        AuditEvent event = validBuilder("permission.granted")
            .context(context)
            .build();

        assertEquals("admin", event.getActorType());
        assertEquals("A-100", event.getActorId());
        assertEquals("203.0.113.10", event.getSourceAddress());
        assertEquals(context.getSessionReference(), event.getSessionReference());
        assertEquals("T-200",
            event.getIdentityFields().asMap().get("business.tenant.id"));
    }

    @Test
    void recordsSnapshotsOnlyWhenExplicitlySelected() {
        AuditEvent defaultEvent = validBuilder("order.approved").build();
        AuditEvent capturedEvent = AuditEvent.builder(OrderAuditAction.APPROVED)
            .category(AuditCategory.DATABASE)
            .type(AuditType.CHANGE)
            .actor(AuditActorType.USER, "U-100")
            .outcome(LogOutcome.SUCCESS)
            .description("Controlled operation description")
            .requestFields(LogFields.of(
                OrderField.ORDER_ID, "O-100",
                OrderField.APPROVAL_LEVEL, 2
            ))
            .responseFields(LogFields.of(
                OrderField.ORDER_STATUS, "APPROVED"
            ))
            .build();

        assertTrue(defaultEvent.getRequestFields().asMap().isEmpty());
        assertTrue(defaultEvent.getResponseFields().asMap().isEmpty());
        assertEquals("O-100",
            capturedEvent.getRequestFields().asMap().get("business.order.id"));
        assertEquals("APPROVED",
            capturedEvent.getResponseFields().asMap().get("business.order.status"));
    }

    @Test
    void rejectsNonEcsTaxonomyValues() {
        assertThrows(IllegalArgumentException.class,
            () -> validBuilder("order.approved").category("audit").build());
        assertThrows(IllegalArgumentException.class,
            () -> validBuilder("order.approved").type("updated").build());
    }

    private AuditEvent.Builder validBuilder(String action) {
        return AuditEvent.builder(action)
            .actor("user", "U-100")
            .outcome(LogOutcome.SUCCESS)
            .description("Controlled operation description");
    }

    private enum OrderAuditAction implements LogEventName {
        APPROVED("order.approved");

        private final String value;

        OrderAuditAction(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    private enum OrderField implements LogFieldName {
        ORDER_ID("business.order.id"),
        APPROVAL_LEVEL("business.approval.level"),
        ORDER_STATUS("business.order.status");

        private final String value;

        OrderField(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }
}
