/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.security.CorrelationIdentifiers;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Immutable representation of one completed inbound HTTP request.
 *
 * <p>Servlet adapters construct this value only after request processing completes. The core access
 * publisher remains independent from Servlet APIs, which allows alternative transports to publish
 * the same stable access-event contract.</p>
 */
public final class AccessLogEvent {
    private static final Pattern METHOD =
        Pattern.compile("[!#$%&'*+.^_`|~0-9A-Za-z-]{1,32}");

    private final String method;
    private final String path;
    private final String route;
    private final int status;
    private final long durationNanos;
    private final String clientAddress;
    private final String protocolVersion;
    private final String requestId;
    private final String traceId;
    private final String spanId;
    private final String userId;
    private final String sessionReference;
    private final Map<String, String> identityFields;
    private final String userAgent;
    private final boolean requestFailed;

    private AccessLogEvent(Builder builder) {
        this.method = requireMethod(builder.method);
        this.path = requirePath(builder.path);
        this.route = builder.route;
        this.status = requireStatus(builder.status);
        this.durationNanos = requireDuration(builder.durationNanos);
        this.clientAddress = builder.clientAddress;
        this.protocolVersion = builder.protocolVersion;
        this.requestId = requireOptionalRequestId(builder.requestId);
        this.traceId = requireOptionalTraceId(builder.traceId);
        this.spanId = requireOptionalSpanId(builder.spanId);
        this.userId = builder.auditContext == null ? null : builder.auditContext.getUserId();
        this.sessionReference = builder.auditContext == null
            ? null
            : builder.auditContext.getSessionReference();
        this.identityFields = builder.auditContext == null
            ? Collections.<String, String>emptyMap()
            : Collections.unmodifiableMap(
                new LinkedHashMap<String, String>(builder.auditContext.getIdentityFields())
            );
        this.userAgent = builder.userAgent;
        this.requestFailed = builder.requestFailed;
    }

    /**
     * Creates a builder for one completed request.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * @return HTTP request method
     */
    public String getMethod() {
        return method;
    }

    /**
     * @return request path without query parameters
     */
    public String getPath() {
        return path;
    }

    /**
     * @return matched application route, or {@code null} when unavailable
     */
    public String getRoute() {
        return route;
    }

    /**
     * @return final HTTP response status
     */
    public int getStatus() {
        return status;
    }

    /**
     * @return request duration in nanoseconds
     */
    public long getDurationNanos() {
        return durationNanos;
    }

    /**
     * @return resolved client address, or {@code null} when unavailable
     */
    public String getClientAddress() {
        return clientAddress;
    }

    /**
     * @return network protocol version, for example {@code 1.1} or {@code 2.0}
     */
    public String getProtocolVersion() {
        return protocolVersion;
    }

    /**
     * @return validated request identifier, or {@code null}
     */
    public String getRequestId() {
        return requestId;
    }

    /**
     * @return validated trace identifier, or {@code null}
     */
    public String getTraceId() {
        return traceId;
    }

    /**
     * @return validated span identifier, or {@code null}
     */
    public String getSpanId() {
        return spanId;
    }

    /**
     * @return stable authenticated user identifier, or {@code null}
     */
    public String getUserId() {
        return userId;
    }

    /**
     * @return one-way pseudonymous session reference, or {@code null}
     */
    public String getSessionReference() {
        return sessionReference;
    }

    /**
     * @return governed business identity fields captured with the authenticated user
     */
    public Map<String, String> getIdentityFields() {
        return identityFields;
    }

    /**
     * @return original user-agent header, or {@code null} when collection is disabled
     */
    public String getUserAgent() {
        return userAgent;
    }

    /**
     * @return whether request processing terminated with an exception or asynchronous failure
     */
    public boolean isRequestFailed() {
        return requestFailed;
    }

    private static String requireMethod(String value) {
        if (value == null || !METHOD.matcher(value).matches()) {
            throw new IllegalArgumentException("HTTP method is missing or invalid: " + value);
        }
        return value;
    }

    private static String requirePath(String value) {
        if (value == null || value.isEmpty() || value.charAt(0) != '/' || value.length() > 8192) {
            throw new IllegalArgumentException("HTTP path must start with '/' and be at most 8192 characters");
        }
        return value;
    }

    private static int requireStatus(int value) {
        if (value < 100 || value > 599) {
            throw new IllegalArgumentException("HTTP status must be between 100 and 599: " + value);
        }
        return value;
    }

    private static long requireDuration(long value) {
        if (value < 0L) {
            throw new IllegalArgumentException("durationNanos must not be negative");
        }
        return value;
    }

    private static String requireOptionalRequestId(String value) {
        if (value != null && !CorrelationIdentifiers.isRequestId(value)) {
            throw new IllegalArgumentException("requestId is invalid");
        }
        return value;
    }

    private static String requireOptionalTraceId(String value) {
        if (value != null && !CorrelationIdentifiers.isTraceId(value)) {
            throw new IllegalArgumentException("traceId is invalid");
        }
        return value;
    }

    private static String requireOptionalSpanId(String value) {
        if (value != null && !CorrelationIdentifiers.isSpanId(value)) {
            throw new IllegalArgumentException("spanId is invalid");
        }
        return value;
    }

    /** Builder for the immutable access-event value. */
    public static final class Builder {
        private String method;
        private String path;
        private String route;
        private int status = 200;
        private long durationNanos;
        private String clientAddress;
        private String protocolVersion;
        private String requestId;
        private String traceId;
        private String spanId;
        private AuditContext auditContext;
        private String userAgent;
        private boolean requestFailed;

        /**
         * @param value request method
         * @return this builder
         */
        public Builder method(String value) {
            this.method = value;
            return this;
        }

        /**
         * @param value request path
         * @return this builder
         */
        public Builder path(String value) {
            this.path = value;
            return this;
        }

        /**
         * @param value matched route
         * @return this builder
         */
        public Builder route(String value) {
            this.route = value;
            return this;
        }

        /**
         * @param value final response status
         * @return this builder
         */
        public Builder status(int value) {
            this.status = value;
            return this;
        }

        /**
         * @param value duration in nanoseconds
         * @return this builder
         */
        public Builder durationNanos(long value) {
            this.durationNanos = value;
            return this;
        }

        /**
         * @param value resolved client address
         * @return this builder
         */
        public Builder clientAddress(String value) {
            this.clientAddress = value;
            return this;
        }

        /**
         * @param value protocol version
         * @return this builder
         */
        public Builder protocolVersion(String value) {
            this.protocolVersion = value;
            return this;
        }

        /**
         * @param value request identifier
         * @return this builder
         */
        public Builder requestId(String value) {
            this.requestId = value;
            return this;
        }

        /**
         * @param value trace identifier
         * @return this builder
         */
        public Builder traceId(String value) {
            this.traceId = value;
            return this;
        }

        /**
         * @param value span identifier
         * @return this builder
         */
        public Builder spanId(String value) {
            this.spanId = value;
            return this;
        }

        /**
         * Adds validated authenticated user and pseudonymous session correlation fields.
         *
         * <p>The client address remains owned by the transport's trusted address resolver.</p>
         *
         * @param value validated audit context, or {@code null}
         * @return this builder
         */
        public Builder auditContext(AuditContext value) {
            this.auditContext = value;
            return this;
        }

        /**
         * @param value original user-agent value
         * @return this builder
         */
        public Builder userAgent(String value) {
            this.userAgent = value;
            return this;
        }

        /**
         * @param value whether request processing failed
         * @return this builder
         */
        public Builder requestFailed(boolean value) {
            this.requestFailed = value;
            return this;
        }

        /**
         * Validates and creates the immutable event.
         *
         * @return completed access event
         */
        public AccessLogEvent build() {
            return new AccessLogEvent(this);
        }
    }
}
