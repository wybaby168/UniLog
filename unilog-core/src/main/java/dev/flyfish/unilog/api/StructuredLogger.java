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
import dev.flyfish.unilog.internal.ErrorCodes;
import dev.flyfish.unilog.internal.EventNames;
import dev.flyfish.unilog.internal.LoggingConstants;
import dev.flyfish.unilog.security.LogSanitizer;

import org.slf4j.Logger;

import java.util.LinkedHashMap;

/**
 * Backend-neutral structured logger built on the common SLF4J 1.7 API surface.
 *
 * <p>Each call validates a stable event name, sanitizes explicitly selected fields, opens a scoped
 * MDC context, and delegates one message to SLF4J. The same API therefore works on the Java 8 and
 * Java 17+ compatibility lines without exposing Logback- or Log4j2-specific types.</p>
 *
 * <p>Exceptions should be logged once at the boundary that decides the final outcome. Lower layers
 * should normally propagate or translate exceptions rather than logging and rethrowing them.</p>
 */
public final class StructuredLogger {
    private final Logger delegate;
    private final LogSanitizer sanitizer;

    StructuredLogger(Logger delegate, LogSanitizer sanitizer) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate must not be null");
        }
        if (sanitizer == null) {
            throw new IllegalArgumentException("sanitizer must not be null");
        }
        this.delegate = delegate;
        this.sanitizer = sanitizer;
    }

    /**
     * @return whether TRACE events are enabled by the active backend
     */
    public boolean isTraceEnabled() {
        return delegate.isTraceEnabled();
    }

    /**
     * @return whether DEBUG events are enabled by the active backend
     */
    public boolean isDebugEnabled() {
        return delegate.isDebugEnabled();
    }

    /**
     * @return whether INFO events are enabled by the active backend
     */
    public boolean isInfoEnabled() {
        return delegate.isInfoEnabled();
    }

    /**
     * @return whether WARN events are enabled by the active backend
     */
    public boolean isWarnEnabled() {
        return delegate.isWarnEnabled();
    }

    /**
     * @return whether ERROR events are enabled by the active backend
     */
    public boolean isErrorEnabled() {
        return delegate.isErrorEnabled();
    }

    /**
     * Logs a TRACE event without additional fields.
     *
     * @param eventName stable lowercase dot-separated event name
     */
    public void trace(String eventName) {
        log(LogLevel.TRACE, eventName, LogOutcome.UNKNOWN, LogFields.empty(), null, null);
    }

    /**
     * Logs a TRACE event.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param fields governed application fields
     */
    public void trace(String eventName, LogFields fields) {
        log(LogLevel.TRACE, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    /**
     * Logs a DEBUG event without additional fields.
     *
     * @param eventName stable lowercase dot-separated event name
     */
    public void debug(String eventName) {
        log(LogLevel.DEBUG, eventName, LogOutcome.UNKNOWN, LogFields.empty(), null, null);
    }

    /**
     * Logs a DEBUG event.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param fields governed application fields
     */
    public void debug(String eventName, LogFields fields) {
        log(LogLevel.DEBUG, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    /**
     * Logs an INFO event without additional fields.
     *
     * @param eventName stable lowercase dot-separated event name
     */
    public void info(String eventName) {
        log(LogLevel.INFO, eventName, LogOutcome.UNKNOWN, LogFields.empty(), null, null);
    }

    /**
     * Logs an INFO event.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param fields governed application fields
     */
    public void info(String eventName, LogFields fields) {
        log(LogLevel.INFO, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    /**
     * Logs a completed INFO-level operation.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param outcome normalized operation outcome
     * @param fields governed application fields
     */
    public void info(String eventName, LogOutcome outcome, LogFields fields) {
        log(LogLevel.INFO, eventName, outcome, fields, null, null);
    }

    /**
     * Logs a WARN event without additional fields.
     *
     * @param eventName stable lowercase dot-separated event name
     */
    public void warn(String eventName) {
        log(LogLevel.WARN, eventName, LogOutcome.UNKNOWN, LogFields.empty(), null, null);
    }

    /**
     * Logs a WARN event.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param fields governed application fields
     */
    public void warn(String eventName, LogFields fields) {
        log(LogLevel.WARN, eventName, LogOutcome.UNKNOWN, fields, null, null);
    }

    /**
     * Logs a WARN event with an optional exception at a decision boundary.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param outcome normalized operation outcome
     * @param fields governed application fields
     * @param throwable associated failure, or {@code null}
     */
    public void warn(String eventName,
                     LogOutcome outcome,
                     LogFields fields,
                     Throwable throwable) {
        log(LogLevel.WARN, eventName, outcome, fields, null, throwable);
    }

    /**
     * Logs an ERROR event without additional fields.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param errorCode stable uppercase application error code
     * @param throwable associated failure
     */
    public void error(String eventName, String errorCode, Throwable throwable) {
        log(
            LogLevel.ERROR,
            eventName,
            LogOutcome.FAILURE,
            LogFields.empty(),
            ErrorCodes.requireValid(errorCode),
            throwable
        );
    }

    /**
     * Logs an ERROR event with governed fields.
     *
     * @param eventName stable lowercase dot-separated event name
     * @param errorCode stable uppercase application error code
     * @param fields governed application fields
     * @param throwable associated failure
     */
    public void error(String eventName,
                      String errorCode,
                      LogFields fields,
                      Throwable throwable) {
        log(
            LogLevel.ERROR,
            eventName,
            LogOutcome.FAILURE,
            fields,
            ErrorCodes.requireValid(errorCode),
            throwable
        );
    }

    /**
     * Logs a TRACE event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     */
    public void trace(LogEventName eventName) {
        trace(eventValue(eventName));
    }

    /**
     * Logs a TRACE event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     * @param fields governed application fields
     */
    public void trace(LogEventName eventName, LogFields fields) {
        trace(eventValue(eventName), fields);
    }

    /**
     * Logs a DEBUG event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     */
    public void debug(LogEventName eventName) {
        debug(eventValue(eventName));
    }

    /**
     * Logs a DEBUG event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     * @param fields governed application fields
     */
    public void debug(LogEventName eventName, LogFields fields) {
        debug(eventValue(eventName), fields);
    }

    /**
     * Logs an INFO event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     */
    public void info(LogEventName eventName) {
        info(eventValue(eventName));
    }

    /**
     * Logs an INFO event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     * @param fields governed application fields
     */
    public void info(LogEventName eventName, LogFields fields) {
        info(eventValue(eventName), fields);
    }

    /**
     * Logs a completed INFO event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     * @param outcome normalized operation outcome
     * @param fields governed application fields
     */
    public void info(LogEventName eventName, LogOutcome outcome, LogFields fields) {
        info(eventValue(eventName), outcome, fields);
    }

    /**
     * Logs a WARN event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     */
    public void warn(LogEventName eventName) {
        warn(eventValue(eventName));
    }

    /**
     * Logs a WARN event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     * @param fields governed application fields
     */
    public void warn(LogEventName eventName, LogFields fields) {
        warn(eventValue(eventName), fields);
    }

    /**
     * Logs a completed WARN event from a type-safe event catalog.
     *
     * @param eventName event catalog entry
     * @param outcome normalized operation outcome
     * @param fields governed application fields
     * @param throwable associated failure, or {@code null}
     */
    public void warn(LogEventName eventName,
                     LogOutcome outcome,
                     LogFields fields,
                     Throwable throwable) {
        warn(eventValue(eventName), outcome, fields, throwable);
    }

    /**
     * Logs an ERROR event using a catalog event and raw compatible error code.
     *
     * @param eventName event catalog entry
     * @param errorCode stable uppercase application error code
     * @param throwable associated failure
     */
    public void error(LogEventName eventName, String errorCode, Throwable throwable) {
        error(eventValue(eventName), errorCode, throwable);
    }

    /**
     * Logs an ERROR event using a catalog event and raw compatible error code.
     *
     * @param eventName event catalog entry
     * @param errorCode stable uppercase application error code
     * @param fields governed application fields
     * @param throwable associated failure
     */
    public void error(LogEventName eventName,
                      String errorCode,
                      LogFields fields,
                      Throwable throwable) {
        error(eventValue(eventName), errorCode, fields, throwable);
    }

    /**
     * Logs an ERROR event entirely from type-safe catalogs.
     *
     * @param eventName event catalog entry
     * @param errorCode error-code catalog entry
     * @param throwable associated failure
     */
    public void error(LogEventName eventName,
                      LogErrorCode errorCode,
                      Throwable throwable) {
        error(eventValue(eventName), errorCodeValue(errorCode), throwable);
    }

    /**
     * Logs an ERROR event with governed fields entirely from type-safe catalogs.
     *
     * @param eventName event catalog entry
     * @param errorCode error-code catalog entry
     * @param fields governed application fields
     * @param throwable associated failure
     */
    public void error(LogEventName eventName,
                      LogErrorCode errorCode,
                      LogFields fields,
                      Throwable throwable) {
        error(eventValue(eventName), errorCodeValue(errorCode), fields, throwable);
    }

    /**
     * Logs a structured event using an explicit severity.
     *
     * <p>Prefer the severity-specific methods in ordinary application code. This method exists for
     * framework adapters and reusable components that select severity dynamically.</p>
     *
     * @param level event severity
     * @param eventName stable lowercase dot-separated event name
     * @param outcome normalized operation outcome
     * @param fields governed application fields
     * @param throwable associated failure, or {@code null}
     */
    public void log(LogLevel level,
                    String eventName,
                    LogOutcome outcome,
                    LogFields fields,
                    Throwable throwable) {
        log(level, eventName, outcome, fields, null, throwable);
    }

    /**
     * Logs a catalog event using an explicit severity.
     *
     * @param level event severity
     * @param eventName event catalog entry
     * @param outcome normalized operation outcome
     * @param fields governed application fields
     * @param throwable associated failure, or {@code null}
     */
    public void log(LogLevel level,
                    LogEventName eventName,
                    LogOutcome outcome,
                    LogFields fields,
                    Throwable throwable) {
        log(level, eventValue(eventName), outcome, fields, throwable);
    }

    private void log(LogLevel level,
                     String eventName,
                     LogOutcome outcome,
                     LogFields fields,
                     String errorCode,
                     Throwable throwable) {
        if (level == null) {
            throw new IllegalArgumentException("level must not be null");
        }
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
        if (errorCode != null) {
            context.put(LoggingConstants.FIELD_ERROR_CODE, errorCode);
        }
        context.putAll(sanitizer.sanitize(fields == null ? LogFields.empty() : fields));

        try (MdcScope ignored = MdcScope.open(context)) {
            write(level, validEventName, throwable);
        }
    }

    private boolean isEnabled(LogLevel level) {
        switch (level) {
            case TRACE:
                return delegate.isTraceEnabled();
            case DEBUG:
                return delegate.isDebugEnabled();
            case INFO:
                return delegate.isInfoEnabled();
            case WARN:
                return delegate.isWarnEnabled();
            case ERROR:
                return delegate.isErrorEnabled();
            default:
                throw new IllegalArgumentException("Unsupported level: " + level);
        }
    }

    private void write(LogLevel level, String eventName, Throwable throwable) {
        switch (level) {
            case TRACE:
                writeTrace(eventName, throwable);
                return;
            case DEBUG:
                writeDebug(eventName, throwable);
                return;
            case INFO:
                writeInfo(eventName, throwable);
                return;
            case WARN:
                writeWarn(eventName, throwable);
                return;
            case ERROR:
                writeError(eventName, throwable);
                return;
            default:
                throw new IllegalArgumentException("Unsupported level: " + level);
        }
    }

    private void writeTrace(String eventName, Throwable throwable) {
        if (throwable == null) {
            delegate.trace(eventName);
        } else {
            delegate.trace(eventName, throwable);
        }
    }

    private void writeDebug(String eventName, Throwable throwable) {
        if (throwable == null) {
            delegate.debug(eventName);
        } else {
            delegate.debug(eventName, throwable);
        }
    }

    private void writeInfo(String eventName, Throwable throwable) {
        if (throwable == null) {
            delegate.info(eventName);
        } else {
            delegate.info(eventName, throwable);
        }
    }

    private void writeWarn(String eventName, Throwable throwable) {
        if (throwable == null) {
            delegate.warn(eventName);
        } else {
            delegate.warn(eventName, throwable);
        }
    }

    private void writeError(String eventName, Throwable throwable) {
        if (throwable == null) {
            delegate.error(eventName);
        } else {
            delegate.error(eventName, throwable);
        }
    }

    private static String eventValue(LogEventName value) {
        if (value == null) {
            throw new IllegalArgumentException("eventName must not be null");
        }
        return value.value();
    }

    private static String errorCodeValue(LogErrorCode value) {
        if (value == null) {
            throw new IllegalArgumentException("errorCode must not be null");
        }
        return value.value();
    }
}
