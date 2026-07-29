package com.company.platform.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StructuredLoggerTest {
    @Test
    void validatesStableEventNames() {
        StructuredLogger logger = new StructuredLoggerFactory().getLogger(StructuredLoggerTest.class);
        assertThrows(IllegalArgumentException.class, () -> logger.info("Order Created"));
        assertDoesNotThrow(() -> logger.info("order.created", LogOutcome.SUCCESS,
            LogFields.of("business.order.id", "O-1")));
    }
}
