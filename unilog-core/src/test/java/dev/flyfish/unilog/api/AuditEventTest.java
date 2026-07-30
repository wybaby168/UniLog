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
/**
 * Verifies audit-event defaults and ECS taxonomy validation.
 */

class AuditEventTest {
    @Test
    void usesValidEcsDefaults() {
        AuditEvent event = AuditEvent.builder("configuration.changed").build();
        assertEquals("configuration", event.getCategory());
        assertEquals("change", event.getType());
    }

    @Test
    void rejectsNonEcsTaxonomyValues() {
        assertThrows(IllegalArgumentException.class,
            () -> AuditEvent.builder("order.approved").category("audit").build());
        assertThrows(IllegalArgumentException.class,
            () -> AuditEvent.builder("order.approved").type("updated").build());
    }
}
