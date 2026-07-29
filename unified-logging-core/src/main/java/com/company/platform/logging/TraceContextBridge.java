package com.company.platform.logging;

import org.slf4j.MDC;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bridges common Micrometer/OpenTelemetry MDC spellings to ECS correlation field names. */
public final class TraceContextBridge {
    private TraceContextBridge() {
    }

    public static Map<String, String> capture() {
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        copyFirst(result, LoggingConstants.FIELD_REQUEST_ID, "request.id", "requestId", "request_id");
        copyFirst(result, LoggingConstants.FIELD_TRACE_ID, "trace.id", "traceId", "trace_id");
        copyFirst(result, LoggingConstants.FIELD_SPAN_ID, "span.id", "spanId", "span_id");
        copyFirst(result, "transaction.id", "transaction.id", "transactionId", "transaction_id");
        return result;
    }

    private static void copyFirst(Map<String, String> target, String targetKey, String... candidates) {
        for (String candidate : candidates) {
            String value = MDC.get(candidate);
            if (value != null && !value.trim().isEmpty()) {
                target.put(targetKey, value);
                return;
            }
        }
    }
}
