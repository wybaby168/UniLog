/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifies MDC overlay installation, nesting, validation, and deterministic restoration. */
class MdcScopeTest {
    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void restoresNestedScopesInLastInFirstOutOrder() {
        MDC.put("request.id", "outer-before");
        Map<String, String> outerValues = new LinkedHashMap<String, String>();
        outerValues.put("request.id", "outer-active");
        outerValues.put("business.order.id", "O-100");

        try (MdcScope outer = MdcScope.open(outerValues)) {
            assertEquals("outer-active", MDC.get("request.id"));
            assertEquals("O-100", MDC.get("business.order.id"));

            Map<String, String> innerValues = new LinkedHashMap<String, String>();
            innerValues.put("request.id", "inner-active");
            innerValues.put("business.order.id", null);
            try (MdcScope inner = MdcScope.open(innerValues)) {
                assertEquals("inner-active", MDC.get("request.id"));
                assertNull(MDC.get("business.order.id"));
            }

            assertEquals("outer-active", MDC.get("request.id"));
            assertEquals("O-100", MDC.get("business.order.id"));
        }

        assertEquals("outer-before", MDC.get("request.id"));
        assertNull(MDC.get("business.order.id"));
    }

    @Test
    void validatesEveryKeyBeforeMutatingMdc() {
        MDC.put("stable", "before");
        Map<String, String> invalid = new LinkedHashMap<String, String>();
        invalid.put("valid", "would-have-been-installed");
        invalid.put("bad\nkey", "rejected");

        assertThrows(IllegalArgumentException.class, () -> MdcScope.open(invalid));
        assertEquals("before", MDC.get("stable"));
        assertNull(MDC.get("valid"));
    }
}
