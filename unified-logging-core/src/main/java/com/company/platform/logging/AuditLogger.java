package com.company.platform.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.UUID;

public final class AuditLogger {
    private final Logger delegate;
    private final LogSanitizer sanitizer;

    public AuditLogger() {
        this(new LogSanitizer());
    }

    public AuditLogger(LogSanitizer sanitizer) {
        this.delegate = LoggerFactory.getLogger(LoggingConstants.AUDIT_LOGGER_NAME);
        this.sanitizer = sanitizer;
    }

    public void log(AuditEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("audit event must not be null");
        }
        LinkedHashMap<String, Object> raw = new LinkedHashMap<String, Object>();
        raw.putAll(TraceContextBridge.capture());
        raw.put("event.id", emptyToDefault(event.getEventId(), UUID.randomUUID().toString()));
        raw.put("event.action", event.getAction());
        raw.put("event.kind", "event");
        raw.put("event.category", event.getCategory());
        raw.put("event.type", event.getType());
        if (event.getOutcome() != null && event.getOutcome() != LogOutcome.UNKNOWN) {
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

    private String emptyToDefault(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }
}
