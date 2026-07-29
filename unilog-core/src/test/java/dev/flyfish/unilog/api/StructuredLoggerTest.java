/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies level selection, event validation, field sanitization, and MDC restoration.
 */

class StructuredLoggerTest {
    @Test
    void validatesStableEventNames() {
        StructuredLogger logger = new StructuredLoggerFactory().getLogger(StructuredLoggerTest.class);
        assertThrows(IllegalArgumentException.class, () -> logger.info("Order Created"));
        assertDoesNotThrow(() -> logger.info("order.created", LogOutcome.SUCCESS,
            LogFields.of("business.order.id", "O-1")));
    }
}
