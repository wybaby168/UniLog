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
import java.util.UUID;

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

    /** Creates an audit logger using the production default sanitizer. */
    public AuditLogger() {
        this(new DefaultLogSanitizer());
    }

    /**
     * Creates an audit logger using an explicit sanitization strategy.
     *
     * @param sanitizer field sanitization strategy
     */
    public AuditLogger(LogSanitizer sanitizer) {
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        this.delegate = LoggerFactory.getLogger(LoggingConstants.AUDIT_LOGGER_NAME);
        this.sanitizer = sanitizer;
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
        raw.put("event.id", event.getEventId() == null ? UUID.randomUUID().toString() : event.getEventId());
        raw.put("event.action", event.getAction());
        raw.put("event.kind", "event");
        raw.put("event.category", event.getCategory());
        raw.put("event.type", event.getType());
        if (event.getOutcome() != LogOutcome.UNKNOWN) {
            raw.put("event.outcome", event.getOutcome().ecsValue());
        }
        raw.put("audit.actor.type", event.getActorType());
        raw.put("audit.actor.id", event.getActorId());
        if ("user".equalsIgnoreCase(event.getActorType())) {
            raw.put("user.id", event.getActorId());
        }
        raw.put("audit.target.type", event.getTargetType());
        raw.put("audit.target.id", event.getTargetId());
        raw.put("audit.reason", event.getReason());
        raw.put("audit.change_summary", event.getChangeSummary());

        LinkedHashMap<String, String> context = new LinkedHashMap<String, String>();
        context.putAll(sanitizer.sanitizeSystemFields(raw));
        context.putAll(sanitizer.sanitize(event.getFields()));
        try (MdcScope ignored = MdcScope.open(context)) {
            delegate.info(event.getAction());
        }
    }
}
