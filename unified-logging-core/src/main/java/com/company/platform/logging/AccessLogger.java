package com.company.platform.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;

/** Emits exactly one INFO completion event per HTTP request. Status and duration are query fields, not log levels. */
public final class AccessLogger {
    private final Logger delegate;
    private final LogSanitizer sanitizer;

    public AccessLogger() {
        this(new LogSanitizer());
    }

    public AccessLogger(LogSanitizer sanitizer) {
        this.delegate = LoggerFactory.getLogger(LoggingConstants.ACCESS_LOGGER_NAME);
        this.sanitizer = sanitizer;
    }

    public void log(AccessLogEvent event) {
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
        fields.put("http.request.method", event.getMethod());
        fields.put("http.response.status_code", effectiveStatus(event));
        fields.put("http.route", event.getRoute());
        fields.put("url.path", event.getPath());
        fields.put("client.address", event.getClientAddress());
        fields.put("network.protocol.version", event.getProtocolVersion());
        fields.put("request.id", event.getRequestId());
        fields.put("trace.id", event.getTraceId());
        fields.put("span.id", event.getSpanId());
        fields.put("user_agent.original", event.getUserAgent());
        try (MdcScope ignored = MdcScope.open(sanitizer.sanitizeSystemFields(fields))) {
            delegate.info("http.server.request");
        }
    }

    private int effectiveStatus(AccessLogEvent event) {
        return event.isRequestFailed() && event.getStatus() < 500 ? 500 : event.getStatus();
    }

    private String outcome(AccessLogEvent event) {
        return effectiveStatus(event) < 400 ? LogOutcome.SUCCESS.ecsValue() : LogOutcome.FAILURE.ecsValue();
    }
}
