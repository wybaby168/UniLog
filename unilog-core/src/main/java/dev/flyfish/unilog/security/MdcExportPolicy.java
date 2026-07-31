/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Selects and sanitizes MDC entries that may be exported into production JSON logs.
 *
 * <p>Logging backends commonly serialize the complete MDC map. That behavior can unintentionally
 * expose values inserted by third-party libraries or legacy code. UniLog exports only documented
 * framework fields plus the governed {@code business.*}, {@code application.*}, and
 * {@code labels.*} namespaces. Known tracing aliases are normalized to ECS field names, correlation
 * identifiers are validated, values are bounded, and secret-bearing keys are redacted.</p>
 *
 * <p>This policy reduces accidental leakage. It is not a security boundary against malicious code
 * running in the same JVM because such code can invoke a logging backend directly.</p>
 */
public final class MdcExportPolicy {
    /** Default maximum number of MDC fields emitted by one log event. */
    public static final int DEFAULT_MAX_EXPORTED_FIELDS = 128;

    private static final Set<String> ALLOWED_EXACT_FIELDS = Collections.unmodifiableSet(
        new HashSet<String>(Arrays.asList(
            "event.id",
            "event.created",
            "event.action",
            "event.kind",
            "event.category",
            "event.type",
            "event.outcome",
            "event.duration",
            "error.code",
            "request.id",
            "trace.id",
            "span.id",
            "transaction.id",
            "http.request.method",
            "http.response.status_code",
            "http.route",
            "url.path",
            "client.address",
            "network.protocol.version",
            "user_agent.original",
            "audit.actor.type",
            "audit.actor.id",
            "audit.target.type",
            "audit.target.id",
            "audit.description",
            "audit.reason",
            "audit.change_summary",
            "user.id",
            "session.reference"
        ))
    );

    private static final String[] ALLOWED_APPLICATION_PREFIXES = {
        "business.",
        "application.",
        "labels.",
        "audit.request.business.",
        "audit.request.application.",
        "audit.request.labels.",
        "audit.response.business.",
        "audit.response.application.",
        "audit.response.labels."
    };

    private final LogSanitizer sanitizer;
    private final int maxExportedFields;

    /** Creates the default production export policy. */
    public MdcExportPolicy() {
        this(new DefaultLogSanitizer(), DEFAULT_MAX_EXPORTED_FIELDS);
    }

    /**
     * Creates a policy with explicit sanitization and cardinality limits.
     *
     * @param sanitizer sanitizer applied to every exported value
     * @param maxExportedFields maximum number of MDC entries written into one event
     * @throws IllegalArgumentException when an argument is null or outside the supported range
     */
    public MdcExportPolicy(LogSanitizer sanitizer, int maxExportedFields) {
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        if (maxExportedFields < 1 || maxExportedFields > 512) {
            throw new IllegalArgumentException("maxExportedFields must be between 1 and 512");
        }
        this.sanitizer = sanitizer;
        this.maxExportedFields = maxExportedFields;
    }

    /**
     * Returns an immutable insertion-ordered map safe for ECS serialization.
     *
     * <p>Canonical ECS keys take precedence over common aliases when both are present.</p>
     *
     * @param context raw MDC values from the logging backend
     * @return selected and sanitized fields; never {@code null}
     */
    public Map<String, String> select(Map<String, ?> context) {
        if (context == null || context.isEmpty()) {
            return Collections.emptyMap();
        }

        LinkedHashMap<String, String> selected = new LinkedHashMap<String, String>();
        for (Map.Entry<String, ?> entry : context.entrySet()) {
            String sourceKey = entry.getKey();
            String canonicalKey = canonicalKey(sourceKey);
            if (canonicalKey != null && canonicalKey.equals(sourceKey)) {
                add(selected, canonicalKey, entry.getValue());
            }
        }
        for (Map.Entry<String, ?> entry : context.entrySet()) {
            String canonicalKey = canonicalKey(entry.getKey());
            if (canonicalKey != null && !selected.containsKey(canonicalKey)) {
                add(selected, canonicalKey, entry.getValue());
            }
        }
        return selected.isEmpty()
            ? Collections.<String, String>emptyMap()
            : Collections.unmodifiableMap(selected);
    }

    private void add(Map<String, String> selected, String key, Object value) {
        if (selected.size() >= maxExportedFields || !isAllowed(key) || !validCorrelationValue(key, value)) {
            return;
        }
        selected.put(key, sanitizer.sanitizeValue(key, value));
    }

    private String canonicalKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        if ("requestId".equals(key) || "request_id".equals(key)) {
            return "request.id";
        }
        if ("traceId".equals(key) || "trace_id".equals(key)) {
            return "trace.id";
        }
        if ("spanId".equals(key) || "span_id".equals(key)) {
            return "span.id";
        }
        if ("transactionId".equals(key) || "transaction_id".equals(key)) {
            return "transaction.id";
        }
        return key;
    }

    private boolean isAllowed(String key) {
        if (ALLOWED_EXACT_FIELDS.contains(key)) {
            return true;
        }
        for (String prefix : ALLOWED_APPLICATION_PREFIXES) {
            if (key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether a selected field must be serialized as a JSON number.
     *
     * @param key canonical field name
     * @return {@code true} for numeric ECS fields
     */
    public static boolean isNumericField(String key) {
        return "event.duration".equals(key) || "http.response.status_code".equals(key);
    }

    private boolean validCorrelationValue(String key, Object value) {
        if (value == null) {
            return false;
        }
        String text = value instanceof CharSequence || value instanceof Number
            ? String.valueOf(value)
            : null;
        if ("request.id".equals(key)) {
            return CorrelationIdentifiers.isRequestId(text);
        }
        if ("trace.id".equals(key) || "transaction.id".equals(key)) {
            return CorrelationIdentifiers.isTraceId(text);
        }
        if ("span.id".equals(key)) {
            return CorrelationIdentifiers.isSpanId(text);
        }
        if ("event.duration".equals(key)) {
            return isNonNegativeLong(text);
        }
        if ("http.response.status_code".equals(key)) {
            return isHttpStatus(text);
        }
        return true;
    }

    private boolean isNonNegativeLong(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        try {
            return Long.parseLong(value) >= 0L;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private boolean isHttpStatus(String value) {
        if (value == null || value.length() != 3) {
            return false;
        }
        try {
            int status = Integer.parseInt(value);
            return status >= 100 && status <= 599;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
