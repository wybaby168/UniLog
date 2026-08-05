/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.context.MdcScope;
import dev.flyfish.unilog.internal.LoggingConstants;
import dev.flyfish.unilog.security.DefaultLogSanitizer;
import dev.flyfish.unilog.security.LogSanitizer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;

/**
 * Default {@link AccessLogPublisher} that emits one INFO completion event per HTTP request.
 *
 * <p>HTTP status and duration remain structured query fields rather than being mapped to log
 * severity. The surrounding transport adapter owns fail-open behavior because only it knows
 * whether an already completed business response must be protected from logging failures.</p>
 */
public final class AccessLogger implements AccessLogPublisher {
    private static final String FIELD_LOCAL_DURATION = "unilog.local.duration";

    private final Logger delegate;
    private final LogSanitizer sanitizer;

    /** Creates a publisher using the production default sanitizer. */
    public AccessLogger() {
        this(new DefaultLogSanitizer());
    }

    /**
     * Creates a publisher using an explicit sanitization strategy.
     *
     * @param sanitizer field sanitization strategy
     */
    public AccessLogger(LogSanitizer sanitizer) {
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        this.delegate = LoggerFactory.getLogger(LoggingConstants.ACCESS_LOGGER_NAME);
        this.sanitizer = sanitizer;
    }

    /**
     * Publishes one completed request event to the dedicated access logger.
     *
     * @param event validated request completion event
     * @throws IllegalArgumentException when the event is {@code null}
     * @throws RuntimeException when the active logging backend rejects publication
     */
    @Override
    public void publish(AccessLogEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("access event must not be null");
        }

        LinkedHashMap<String, Object> fields = new LinkedHashMap<String, Object>();
        fields.put("event.action", "http.server.request");
        fields.put("event.kind", "event");
        fields.put("event.category", "web");
        fields.put("event.type", "access");
        fields.put("event.outcome", outcome(event));
        fields.put("event.duration", event.getDurationNanos());
        fields.put(FIELD_LOCAL_DURATION, localDuration(event.getDurationNanos()));
        fields.put("http.request.method", event.getMethod());
        fields.put("http.response.status_code", effectiveStatus(event));
        fields.put("http.route", event.getRoute());
        fields.put("url.path", event.getPath());
        fields.put("client.address", event.getClientAddress());
        fields.put("network.protocol.version", event.getProtocolVersion());
        fields.put("request.id", event.getRequestId());
        fields.put("trace.id", event.getTraceId());
        fields.put("span.id", event.getSpanId());
        fields.put("user.id", event.getUserId());
        fields.put("session.reference", event.getSessionReference());
        fields.putAll(event.getIdentityFields());
        fields.put("user_agent.original", event.getUserAgent());

        try (MdcScope ignored = MdcScope.open(sanitizer.sanitizeSystemFields(fields))) {
            delegate.info("http.server.request");
        }
    }

    /**
     * Backward-compatible alias for {@link #publish(AccessLogEvent)}.
     *
     * @param event completed request event
     * @deprecated use {@link #publish(AccessLogEvent)}
     */
    @Deprecated
    public void log(AccessLogEvent event) {
        publish(event);
    }

    private int effectiveStatus(AccessLogEvent event) {
        return event.isRequestFailed() && event.getStatus() < 500 ? 500 : event.getStatus();
    }

    private String outcome(AccessLogEvent event) {
        return effectiveStatus(event) < 400
            ? LogOutcome.SUCCESS.ecsValue()
            : LogOutcome.FAILURE.ecsValue();
    }

    private String localDuration(long durationNanos) {
        if (durationNanos < 1_000_000L) {
            return "<1ms";
        }
        return (durationNanos / 1_000_000L) + "ms";
    }
}
