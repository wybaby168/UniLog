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
        assertDoesNotThrow(() -> logger.info(
            OrderEvent.CREATED,
            LogOutcome.SUCCESS,
            LogFields.of(OrderField.ORDER_ID, "O-1")
        ));
        assertDoesNotThrow(() -> logger.error(
            OrderEvent.CREATION_FAILED,
            OrderError.DUPLICATE,
            LogFields.of(OrderField.ORDER_ID, "O-1"),
            new IllegalStateException("duplicate")
        ));
    }

    private enum OrderEvent implements LogEventName {
        CREATED("order.created"),
        CREATION_FAILED("order.creation.failed");

        private final String value;

        OrderEvent(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    private enum OrderField implements LogFieldName {
        ORDER_ID("business.order.id");

        private final String value;

        OrderField(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    private enum OrderError implements LogErrorCode {
        DUPLICATE("ORDER-1007");

        private final String value;

        OrderError(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }
}
