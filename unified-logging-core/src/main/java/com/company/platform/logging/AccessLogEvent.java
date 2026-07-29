package com.company.platform.logging;

public final class AccessLogEvent {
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
    private final String userAgent;
    private final boolean requestFailed;

    private AccessLogEvent(Builder builder) {
        this.method = builder.method;
        this.path = builder.path;
        this.route = builder.route;
        this.status = builder.status;
        this.durationNanos = builder.durationNanos;
        this.clientAddress = builder.clientAddress;
        this.protocolVersion = builder.protocolVersion;
        this.requestId = builder.requestId;
        this.traceId = builder.traceId;
        this.spanId = builder.spanId;
        this.userAgent = builder.userAgent;
        this.requestFailed = builder.requestFailed;
    }

    public static Builder builder() { return new Builder(); }
    public String getMethod() { return method; }
    public String getPath() { return path; }
    public String getRoute() { return route; }
    public int getStatus() { return status; }
    public long getDurationNanos() { return durationNanos; }
    public String getClientAddress() { return clientAddress; }
    public String getProtocolVersion() { return protocolVersion; }
    public String getRequestId() { return requestId; }
    public String getTraceId() { return traceId; }
    public String getSpanId() { return spanId; }
    public String getUserAgent() { return userAgent; }
    public boolean isRequestFailed() { return requestFailed; }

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
        private String userAgent;
        private boolean requestFailed;

        public Builder method(String value) { this.method = value; return this; }
        public Builder path(String value) { this.path = value; return this; }
        public Builder route(String value) { this.route = value; return this; }
        public Builder status(int value) { this.status = value; return this; }
        public Builder durationNanos(long value) { this.durationNanos = value; return this; }
        public Builder clientAddress(String value) { this.clientAddress = value; return this; }
        public Builder protocolVersion(String value) { this.protocolVersion = value; return this; }
        public Builder requestId(String value) { this.requestId = value; return this; }
        public Builder traceId(String value) { this.traceId = value; return this; }
        public Builder spanId(String value) { this.spanId = value; return this; }
        public Builder userAgent(String value) { this.userAgent = value; return this; }
        public Builder requestFailed(boolean value) { this.requestFailed = value; return this; }
        public AccessLogEvent build() { return new AccessLogEvent(this); }
    }
}
