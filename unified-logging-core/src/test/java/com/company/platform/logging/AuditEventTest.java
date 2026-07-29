package com.company.platform.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
