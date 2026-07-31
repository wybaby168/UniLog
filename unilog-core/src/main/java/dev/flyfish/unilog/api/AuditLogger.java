/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.context.MdcScope;
import dev.flyfish.unilog.context.TraceContextBridge;
import dev.flyfish.unilog.internal.LoggingConstants;
import dev.flyfish.unilog.security.DefaultLogSanitizer;
import dev.flyfish.unilog.security.LogSanitizer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publishes security and compliance facts to the dedicated synchronous audit channel.
 *
 * <p>The supplied Logback and Log4j2 configurations keep this logger outside ordinary asynchronous
 * queues and request an immediate flush. Applications that require nonrepudiation must additionally
 * ship audit events to independently controlled immutable storage.</p>
 */
public final class AuditLogger {
    private final Logger delegate;
    private final LogSanitizer sanitizer;
    private final AppendOnlyAuditSink appendOnlySink;

    /** Creates an audit logger using the production default sanitizer. */
    public AuditLogger() {
        this(new DefaultLogSanitizer(), null);
    }

    /**
     * Creates an audit logger using an explicit sanitization strategy.
     *
     * @param sanitizer field sanitization strategy
     */
    public AuditLogger(LogSanitizer sanitizer) {
        this(sanitizer, null);
    }

    /**
     * Creates an audit logger with a required external append-only sink.
     *
     * @param appendOnlySink durable immutable-storage adapter
     */
    public AuditLogger(AppendOnlyAuditSink appendOnlySink) {
        this(new DefaultLogSanitizer(), requireSink(appendOnlySink));
    }

    /**
     * Creates an audit logger with explicit sanitization and an optional append-only sink.
     *
     * <p>When a sink is supplied, local and external publication are both attempted. Any failure is
     * propagated after both attempts so callers can fail closed or start recovery without silently
     * losing the other audit copy.</p>
     *
     * @param sanitizer field sanitization strategy
     * @param appendOnlySink durable immutable-storage adapter, or {@code null} for local-only mode
     */
    public AuditLogger(LogSanitizer sanitizer, AppendOnlyAuditSink appendOnlySink) {
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        this.delegate = LoggerFactory.getLogger(LoggingConstants.AUDIT_LOGGER_NAME);
        this.sanitizer = sanitizer;
        this.appendOnlySink = appendOnlySink;
    }

    /**
     * Reports whether an external append-only adapter is wired.
     *
     * <p>This is suitable for startup/readiness policy checks, but does not replace a storage
     * provider health check or a periodic durable-write probe.</p>
     *
     * @return {@code true} when external immutable publication is configured
     */
    public boolean isAppendOnlySinkConfigured() {
        return appendOnlySink != null;
    }

    /**
     * Publishes one immutable audit fact.
     *
     * @param event validated audit event
     * @throws IllegalArgumentException when the event is {@code null}
     * @throws RuntimeException when the logging backend rejects publication
     */
    public void log(AuditEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("audit event must not be null");
        }

        LinkedHashMap<String, Object> raw = new LinkedHashMap<String, Object>();
        raw.putAll(TraceContextBridge.capture());
        raw.put("event.id", event.getEventId());
        raw.put("event.created", event.getOccurredAt());
        raw.put("event.action", event.getAction());
        raw.put("event.kind", "event");
        raw.put("event.category", event.getCategory());
        raw.put("event.type", event.getType());
        raw.put("event.outcome", event.getOutcome().ecsValue());
        raw.put("audit.actor.type", event.getActorType());
        raw.put("audit.actor.id", event.getActorId());
        if ("user".equalsIgnoreCase(event.getActorType())
            || "admin".equalsIgnoreCase(event.getActorType())) {
            raw.put("user.id", event.getActorId());
        }
        raw.put("client.address", event.getSourceAddress());
        raw.put("session.reference", event.getSessionReference());
        raw.put("audit.target.type", event.getTargetType());
        raw.put("audit.target.id", event.getTargetId());
        raw.put("audit.description", event.getDescription());
        raw.put("audit.reason", event.getReason());
        raw.put("audit.change_summary", event.getChangeSummary());

        LinkedHashMap<String, String> context = new LinkedHashMap<String, String>();
        context.putAll(sanitizer.sanitizeSystemFields(raw));
        context.putAll(sanitizer.sanitize(event.getIdentityFields()));
        context.putAll(sanitizer.sanitize(event.getFields()));
        addPrefixed(context, "audit.request.", sanitizer.sanitize(event.getRequestFields()));
        addPrefixed(context, "audit.response.", sanitizer.sanitize(event.getResponseFields()));
        AuditRecord entry = new AuditRecord(event, context);

        RuntimeException publicationFailure = null;
        try {
            try (MdcScope ignored = MdcScope.open(context)) {
                delegate.info(event.getAction());
            }
        } catch (RuntimeException failure) {
            publicationFailure = failure;
        }
        if (appendOnlySink != null) {
            try {
                appendOnlySink.append(entry);
            } catch (RuntimeException failure) {
                if (publicationFailure == null) {
                    publicationFailure = failure;
                } else if (publicationFailure != failure) {
                    publicationFailure.addSuppressed(failure);
                }
            }
        }
        if (publicationFailure != null) {
            throw publicationFailure;
        }
    }

    private static AppendOnlyAuditSink requireSink(AppendOnlyAuditSink value) {
        if (value == null) {
            throw new IllegalArgumentException("appendOnlySink must not be null");
        }
        return value;
    }

    private static void addPrefixed(LinkedHashMap<String, String> target,
                                    String prefix,
                                    Map<String, String> source) {
        for (Map.Entry<String, String> entry : source.entrySet()) {
            target.put(prefix + entry.getKey(), entry.getValue());
        }
    }
}
