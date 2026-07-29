package com.company.platform.logging;

import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

/** Backend-neutral structured logger that works with SLF4J 1.7 and 2.x. */
public final class StructuredLogger {
    private final Logger delegate;
    private final LogSanitizer sanitizer;

    StructuredLogger(Logger delegate, LogSanitizer sanitizer) {
        this.delegate = delegate;
        this.sanitizer = sanitizer;
    }

    public boolean isTraceEnabled() { return delegate.isTraceEnabled(); }
    public boolean isDebugEnabled() { return delegate.isDebugEnabled(); }
    public boolean isInfoEnabled() { return delegate.isInfoEnabled(); }
    public boolean isWarnEnabled() { return delegate.isWarnEnabled(); }
    public boolean isErrorEnabled() { return delegate.isErrorEnabled(); }

    public void trace(String eventName) {
        log(LogLevel.TRACE, eventName, LogOutcome.UNKNOWN, LogFields.empty(), null, null);
    }

    public void trace(String eventName, LogFields fields) {
        log(LogLevel.TRACE, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    public void debug(String eventName, LogFields fields) {
        log(LogLevel.DEBUG, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    public void info(String eventName) {
        log(LogLevel.INFO, eventName, LogOutcome.UNKNOWN, LogFields.empty(), null, null);
    }

    public void info(String eventName, LogFields fields) {
        log(LogLevel.INFO, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    public void info(String eventName, LogOutcome outcome, LogFields fields) {
        log(LogLevel.INFO, eventName, outcome, fields, null, null);
    }

    public void warn(String eventName, LogFields fields) {
        log(LogLevel.WARN, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    public void warn(String eventName, LogOutcome outcome, LogFields fields, Throwable throwable) {
        log(LogLevel.WARN, eventName, outcome, fields, null, throwable);
    }

    public void error(String eventName, String errorCode, Throwable throwable) {
        log(LogLevel.ERROR, eventName, LogOutcome.FAILURE, LogFields.empty(), errorCode, throwable);
    }

    public void error(String eventName, String errorCode, LogFields fields, Throwable throwable) {
        log(LogLevel.ERROR, eventName, LogOutcome.FAILURE, fields, errorCode, throwable);
    }

    public void log(LogLevel level, String eventName, LogOutcome outcome, LogFields fields, Throwable throwable) {
        log(level, eventName, outcome, fields, null, throwable);
    }

    private void log(LogLevel level, String eventName, LogOutcome outcome, LogFields fields,
                     String errorCode, Throwable throwable) {
        String validEventName = EventNames.requireValid(eventName);
        if (!isEnabled(level)) {
            return;
        }
        LinkedHashMap<String, String> context = new LinkedHashMap<String, String>();
        context.putAll(TraceContextBridge.capture());
        context.put(LoggingConstants.FIELD_EVENT_ACTION, validEventName);
        context.put(LoggingConstants.FIELD_EVENT_KIND, "event");
        if (outcome != null && outcome != LogOutcome.UNKNOWN) {
            context.put(LoggingConstants.FIELD_EVENT_OUTCOME, outcome.ecsValue());
        }
        if (errorCode != null && !errorCode.trim().isEmpty()) {
            context.put(LoggingConstants.FIELD_ERROR_CODE, sanitizer.sanitizeText(errorCode));
        }
        context.putAll(sanitizer.sanitize(fields));

        try (MdcScope ignored = MdcScope.open(context)) {
            write(level, validEventName, throwable);
        }
    }

    private boolean isEnabled(LogLevel level) {
        switch (level) {
            case TRACE: return delegate.isTraceEnabled();
            case DEBUG: return delegate.isDebugEnabled();
            case INFO: return delegate.isInfoEnabled();
            case WARN: return delegate.isWarnEnabled();
            case ERROR: return delegate.isErrorEnabled();
            default: throw new IllegalArgumentException("Unsupported level: " + level);
        }
    }

    private void write(LogLevel level, String eventName, Throwable throwable) {
        switch (level) {
            case TRACE:
                if (throwable == null) delegate.trace(eventName); else delegate.trace(eventName, throwable);
                break;
            case DEBUG:
                if (throwable == null) delegate.debug(eventName); else delegate.debug(eventName, throwable);
                break;
            case INFO:
                if (throwable == null) delegate.info(eventName); else delegate.info(eventName, throwable);
                break;
            case WARN:
                if (throwable == null) delegate.warn(eventName); else delegate.warn(eventName, throwable);
                break;
            case ERROR:
                if (throwable == null) delegate.error(eventName); else delegate.error(eventName, throwable);
                break;
            default:
                throw new IllegalArgumentException("Unsupported level: " + level);
        }
    }
}
