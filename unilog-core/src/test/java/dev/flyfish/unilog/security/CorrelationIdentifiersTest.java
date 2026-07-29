/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies conservative validation of request, trace, transaction, and span identifiers. */
class CorrelationIdentifiersTest {
    @Test
    void acceptsSupportedNonzeroIdentifiers() {
        assertTrue(CorrelationIdentifiers.isRequestId("gateway-request-1234"));
        assertTrue(CorrelationIdentifiers.isTraceId("4bf92f3577b34da6a3ce929d0e0e4736"));
        assertTrue(CorrelationIdentifiers.isTraceId("4bf92f3577b34da6"));
        assertTrue(CorrelationIdentifiers.isSpanId("00f067aa0ba902b7"));
    }

    @Test
    void rejectsZerosControlsAndUnsupportedWidths() {
        assertFalse(CorrelationIdentifiers.isRequestId("request\nforged"));
        assertFalse(CorrelationIdentifiers.isTraceId("00000000000000000000000000000000"));
        assertFalse(CorrelationIdentifiers.isTraceId("abc"));
        assertFalse(CorrelationIdentifiers.isSpanId("0000000000000000"));
        assertFalse(CorrelationIdentifiers.isSpanId("00f067aa0ba902b700"));
    }
}
