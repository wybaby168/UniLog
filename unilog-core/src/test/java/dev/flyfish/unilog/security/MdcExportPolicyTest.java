/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies MDC allowlisting, alias normalization, validation, and secret redaction. */
class MdcExportPolicyTest {
    private final MdcExportPolicy policy = new MdcExportPolicy();

    @Test
    void exportsApprovedFieldsAndDropsUnknownNamespaces() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("business.order.id", "O-100");
        input.put("third.party.context", "must-not-leak");
        input.put("unilog.local.duration", "47ms");

        Map<String, String> selected = policy.select(input);

        assertEquals("O-100", selected.get("business.order.id"));
        assertFalse(selected.containsKey("third.party.context"));
        assertFalse(selected.containsKey("unilog.local.duration"));
    }


    @Test
    void exportsDocumentedLabelsNamespace() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("labels.channel", "web");
        input.put("user.id", "U-100");
        input.put("client.address", "203.0.113.10");
        input.put("session.reference",
            "sha256:8e32a43bfc7d222c07c8d93e5956ef18d2641cc8d1ba9c905d31dcec02b2e04f");
        input.put("event.created", "2026-07-30T03:53:00Z");
        input.put("audit.description", "User changed a permission");

        Map<String, String> selected = policy.select(input);

        assertEquals("web", selected.get("labels.channel"));
        assertEquals("U-100", selected.get("user.id"));
        assertEquals("203.0.113.10", selected.get("client.address"));
        assertTrue(selected.containsKey("session.reference"));
        assertEquals("2026-07-30T03:53:00Z", selected.get("event.created"));
        assertEquals("User changed a permission", selected.get("audit.description"));
    }

    @Test
    void normalizesTraceAliasesAndRejectsInvalidIdentifiers() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("traceId", "4bf92f3577b34da6a3ce929d0e0e4736");
        input.put("spanId", "0000000000000000");
        input.put("requestId", "short");

        Map<String, String> selected = policy.select(input);

        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", selected.get("trace.id"));
        assertFalse(selected.containsKey("span.id"));
        assertFalse(selected.containsKey("request.id"));
    }

    @Test
    void validatesNumericEcsFieldsAndPrefersCanonicalCorrelationKeys() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("http.response.status_code", 204);
        input.put("event.duration", 42L);
        input.put("trace.id", "4bf92f3577b34da6a3ce929d0e0e4736");
        input.put("traceId", "11111111111111111111111111111111");
        input.put("http.route", "/orders/{id}");
        input.put("http.response.status_code.invalid", "700");

        Map<String, String> selected = policy.select(input);

        assertEquals("204", selected.get("http.response.status_code"));
        assertEquals("42", selected.get("event.duration"));
        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", selected.get("trace.id"));
        assertEquals("/orders/{id}", selected.get("http.route"));
        assertFalse(selected.containsKey("http.response.status_code.invalid"));
        assertTrue(MdcExportPolicy.isNumericField("event.duration"));
    }

    @Test
    void rejectsOutOfRangeNumericEcsValues() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("http.response.status_code", 99);
        input.put("event.duration", -1L);

        Map<String, String> selected = policy.select(input);

        assertFalse(selected.containsKey("http.response.status_code"));
        assertFalse(selected.containsKey("event.duration"));
    }

    @Test
    void redactsSecretBearingBusinessKeys() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("business.api_token", "secret-value");

        Map<String, String> selected = policy.select(input);

        assertTrue(selected.containsKey("business.api_token"));
        assertEquals(DefaultLogSanitizer.REDACTED, selected.get("business.api_token"));
    }

    @Test
    void exportsOnlyGovernedAuditSnapshotNamespaces() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("audit.request.business.order.id", "O-100");
        input.put("audit.response.application.result.code", "OK");
        input.put("audit.request.raw_body", "must-not-leak");

        Map<String, String> selected = policy.select(input);

        assertEquals("O-100", selected.get("audit.request.business.order.id"));
        assertEquals("OK", selected.get("audit.response.application.result.code"));
        assertFalse(selected.containsKey("audit.request.raw_body"));
    }
}
