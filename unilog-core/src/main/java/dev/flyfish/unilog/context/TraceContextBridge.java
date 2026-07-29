/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.context;

import dev.flyfish.unilog.internal.LoggingConstants;
import dev.flyfish.unilog.security.CorrelationIdentifiers;

import org.slf4j.MDC;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bridges common Micrometer and OpenTelemetry MDC aliases to canonical ECS correlation fields.
 *
 * <p>Only validated request, trace, span, and transaction identifiers are returned. Invalid or
 * attacker-controlled values are ignored rather than copied into local or production output.</p>
 */
public final class TraceContextBridge {
    private TraceContextBridge() {
    }

    /**
     * Captures the first valid value for each supported correlation field.
     *
     * @return insertion-ordered canonical correlation fields
     */
    public static Map<String, String> capture() {
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        copyRequestId(result, LoggingConstants.FIELD_REQUEST_ID, "request.id", "requestId", "request_id");
        copyTraceId(result, LoggingConstants.FIELD_TRACE_ID, "trace.id", "traceId", "trace_id");
        copySpanId(result, LoggingConstants.FIELD_SPAN_ID, "span.id", "spanId", "span_id");
        copyTraceId(result, "transaction.id", "transaction.id", "transactionId", "transaction_id");
        return result;
    }

    private static void copyRequestId(Map<String, String> target,
                                      String targetKey,
                                      String... candidates) {
        copyFirst(target, targetKey, IdentifierType.REQUEST, candidates);
    }

    private static void copyTraceId(Map<String, String> target,
                                    String targetKey,
                                    String... candidates) {
        copyFirst(target, targetKey, IdentifierType.TRACE, candidates);
    }

    private static void copySpanId(Map<String, String> target,
                                   String targetKey,
                                   String... candidates) {
        copyFirst(target, targetKey, IdentifierType.SPAN, candidates);
    }

    private static void copyFirst(Map<String, String> target,
                                  String targetKey,
                                  IdentifierType type,
                                  String... candidates) {
        for (String candidate : candidates) {
            String value = MDC.get(candidate);
            if (type.isValid(value)) {
                target.put(targetKey, value);
                return;
            }
        }
    }

    private enum IdentifierType {
        REQUEST {
            @Override
            boolean isValid(String value) {
                return CorrelationIdentifiers.isRequestId(value);
            }
        },
        TRACE {
            @Override
            boolean isValid(String value) {
                return CorrelationIdentifiers.isTraceId(value);
            }
        },
        SPAN {
            @Override
            boolean isValid(String value) {
                return CorrelationIdentifiers.isSpanId(value);
            }
        };

        abstract boolean isValid(String value);
    }
}
