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
 * Verifies structured-field validation, immutability, and reserved namespace enforcement.
 */

class LogFieldsTest {
    @Test
    void createsImmutableFields() {
        LogFields fields = LogFields.of("business.order.id", "O-1", "labels.channel", "web");
        assertEquals("O-1", fields.asMap().get("business.order.id"));
        assertThrows(UnsupportedOperationException.class, () -> fields.asMap().put("x", "y"));
    }

    @Test
    void acceptsTypeSafeFieldCatalogs() {
        LogFields fields = LogFields.of(
            OrderField.ORDER_ID, "O-1",
            CommonLogField.LABELS_CHANNEL, "web"
        );

        assertEquals("O-1", fields.asMap().get("business.order.id"));
        assertEquals("web", fields.asMap().get("labels.channel"));
        assertThrows(IllegalArgumentException.class,
            () -> LogFields.builder().put((LogFieldName) null, "bad"));
    }

    @Test
    void rejectsFrameworkOwnedFields() {
        assertThrows(IllegalArgumentException.class, () -> LogFields.of("event.action", "spoof"));
        assertThrows(IllegalArgumentException.class, () -> LogFields.of("request.id", "spoof"));
        assertThrows(IllegalArgumentException.class, () -> LogFields.of("UpperCase", "bad"));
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
}
