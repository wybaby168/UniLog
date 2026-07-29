package com.company.platform.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogFieldsTest {
    @Test
    void createsImmutableFields() {
        LogFields fields = LogFields.of("business.order.id", "O-1", "labels.channel", "web");
        assertEquals("O-1", fields.asMap().get("business.order.id"));
        assertThrows(UnsupportedOperationException.class, () -> fields.asMap().put("x", "y"));
    }

    @Test
    void rejectsFrameworkOwnedFields() {
        assertThrows(IllegalArgumentException.class, () -> LogFields.of("event.action", "spoof"));
        assertThrows(IllegalArgumentException.class, () -> LogFields.of("request.id", "spoof"));
        assertThrows(IllegalArgumentException.class, () -> LogFields.of("UpperCase", "bad"));
    }
}
