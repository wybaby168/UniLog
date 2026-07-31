/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.config;

import dev.flyfish.unilog.security.DefaultLogSanitizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Spring-independent configuration model shared by both Spring Boot compatibility lines.
 *
 * <p>The model intentionally contains only Java 8 types. Spring Boot adapters bind the
 * {@code flyfish.unilog} namespace to this object and then pass the relevant policy groups to core
 * services. Security-sensitive ranges are validated by the consuming strategy constructors and by
 * the early {@code LoggingBootstrap} resolver.</p>
 */
public class LoggingSettings {
    private LoggingMode mode = LoggingMode.AUTO;
    private LoggingBackend backend = LoggingBackend.AUTO;
    private String environment;
    private String serviceVersion = "unknown";
    private String nodeName;
    private String rootLevel = "INFO";
    private int retentionDays = 186;
    private boolean forceConfig;
    private FileSettings file = new FileSettings();
    private AsyncSettings async = new AsyncSettings();
    private AccessSettings access = new AccessSettings();
    private IdentitySettings identity = new IdentitySettings();
    private SecuritySettings security = new SecuritySettings();

    /**
     * @return configured output mode, defaulting to {@link LoggingMode#AUTO}
     */
    public LoggingMode getMode() {
        return mode;
    }

    /**
     * @param mode output mode; {@code null} resets automatic selection
     */
    public void setMode(LoggingMode mode) {
        this.mode = mode == null ? LoggingMode.AUTO : mode;
    }

    /**
     * @return configured backend, defaulting to {@link LoggingBackend#AUTO}
     */
    public LoggingBackend getBackend() {
        return backend;
    }

    /**
     * @param backend backend selection; {@code null} resets automatic detection
     */
    public void setBackend(LoggingBackend backend) {
        this.backend = backend == null ? LoggingBackend.AUTO : backend;
    }

    /**
     * @return logical deployment environment, or {@code null} when inferred
     */
    public String getEnvironment() {
        return environment;
    }

    /**
     * @param environment logical deployment environment
     */
    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    /**
     * @return application version written to {@code service.version}
     */
    public String getServiceVersion() {
        return serviceVersion;
    }

    /**
     * @param serviceVersion application version written to every event
     */
    public void setServiceVersion(String serviceVersion) {
        this.serviceVersion = serviceVersion;
    }

    /**
     * @return service-node identifier, or {@code null} when inferred
     */
    public String getNodeName() {
        return nodeName;
    }

    /**
     * @param nodeName stable identifier of the running service instance
     */
    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    /**
     * @return root logger level
     */
    public String getRootLevel() {
        return rootLevel;
    }

    /**
     * @param rootLevel root logger level accepted by both supported backends
     */
    public void setRootLevel(String rootLevel) {
        this.rootLevel = rootLevel;
    }

    /**
     * @return local archive history window in days
     */
    public int getRetentionDays() {
        return retentionDays;
    }

    /**
     * @param retentionDays local archive history window in days
     */
    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    /**
     * @return whether UniLog replaces an explicitly configured {@code logging.config}
     */
    public boolean isForceConfig() {
        return forceConfig;
    }

    /**
     * @param forceConfig whether UniLog may replace a custom backend configuration
     */
    public void setForceConfig(boolean forceConfig) {
        this.forceConfig = forceConfig;
    }

    /**
     * @return non-null rolling-file settings
     */
    public FileSettings getFile() {
        return file;
    }

    /**
     * @param file rolling-file settings; {@code null} restores defaults
     */
    public void setFile(FileSettings file) {
        this.file = file == null ? new FileSettings() : file;
    }

    /**
     * @return non-null asynchronous delivery settings
     */
    public AsyncSettings getAsync() {
        return async;
    }

    /**
     * @param async asynchronous delivery settings; {@code null} restores defaults
     */
    public void setAsync(AsyncSettings async) {
        this.async = async == null ? new AsyncSettings() : async;
    }

    /**
     * @return non-null Servlet access-log settings
     */
    public AccessSettings getAccess() {
        return access;
    }

    /**
     * @param access Servlet access-log settings; {@code null} restores defaults
     */
    public void setAccess(AccessSettings access) {
        this.access = access == null ? new AccessSettings() : access;
    }

    /**
     * @return non-null authenticated identity propagation settings
     */
    public IdentitySettings getIdentity() {
        return identity;
    }

    /**
     * @param identity identity propagation settings; {@code null} restores defaults
     */
    public void setIdentity(IdentitySettings identity) {
        this.identity = identity == null ? new IdentitySettings() : identity;
    }

    /**
     * @return non-null structured-field security settings
     */
    public SecuritySettings getSecurity() {
        return security;
    }

    /**
     * @param security field-security settings; {@code null} restores defaults
     */
    public void setSecurity(SecuritySettings security) {
        this.security = security == null ? new SecuritySettings() : security;
    }

    /** Rolling-file base directory and per-channel limits. */
    public static class FileSettings {
        private String baseDir;
        private ChannelSettings application = new ChannelSettings("100MB", "20GB");
        private ChannelSettings access = new ChannelSettings("200MB", "40GB");
        private ChannelSettings audit = new ChannelSettings("100MB", "20GB");

        /**
         * @return base log directory, or {@code null} when derived from service metadata
         */
        public String getBaseDir() {
            return baseDir;
        }

        /**
         * @param baseDir writable base directory for current and archived log files
         */
        public void setBaseDir(String baseDir) {
            this.baseDir = baseDir;
        }

        /**
         * @return application-channel rolling limits
         */
        public ChannelSettings getApplication() {
            return application;
        }

        /**
         * @param application application-channel limits; {@code null} restores defaults
         */
        public void setApplication(ChannelSettings application) {
            this.application = application == null
                ? new ChannelSettings("100MB", "20GB")
                : application;
        }

        /**
         * @return access-channel rolling limits
         */
        public ChannelSettings getAccess() {
            return access;
        }

        /**
         * @param access access-channel limits; {@code null} restores defaults
         */
        public void setAccess(ChannelSettings access) {
            this.access = access == null
                ? new ChannelSettings("200MB", "40GB")
                : access;
        }

        /**
         * @return audit-channel rolling limits
         */
        public ChannelSettings getAudit() {
            return audit;
        }

        /**
         * @param audit audit-channel limits; {@code null} restores defaults
         */
        public void setAudit(ChannelSettings audit) {
            this.audit = audit == null
                ? new ChannelSettings("100MB", "20GB")
                : audit;
        }
    }

    /** Size-based rolling and aggregate archive limits for one physical log channel. */
    public static class ChannelSettings {
        private String maxFileSize;
        private String totalSizeCap;

        /** Creates an empty instance for configuration binding. */
        public ChannelSettings() {
        }

        /**
         * Creates a channel configuration with explicit defaults.
         *
         * @param maxFileSize maximum active archive segment size
         * @param totalSizeCap maximum aggregate size of retained archives
         */
        public ChannelSettings(String maxFileSize, String totalSizeCap) {
            this.maxFileSize = maxFileSize;
            this.totalSizeCap = totalSizeCap;
        }

        /**
         * @return maximum size of one archive segment
         */
        public String getMaxFileSize() {
            return maxFileSize;
        }

        /**
         * @param maxFileSize positive size using KB, MB, or GB
         */
        public void setMaxFileSize(String maxFileSize) {
            this.maxFileSize = maxFileSize;
        }

        /**
         * @return maximum aggregate size of retained archives
         */
        public String getTotalSizeCap() {
            return totalSizeCap;
        }

        /**
         * @param totalSizeCap positive aggregate size using KB, MB, or GB
         */
        public void setTotalSizeCap(String totalSizeCap) {
            this.totalSizeCap = totalSizeCap;
        }
    }

    /** Queue capacities for non-audit asynchronous channels. */
    public static class AsyncSettings {
        private int applicationQueueSize = 8192;
        private int accessQueueSize = 16384;

        /**
         * @return bounded application-log queue capacity
         */
        public int getApplicationQueueSize() {
            return applicationQueueSize;
        }

        /**
         * @param applicationQueueSize bounded application-log queue capacity
         */
        public void setApplicationQueueSize(int applicationQueueSize) {
            this.applicationQueueSize = applicationQueueSize;
        }

        /**
         * @return bounded access-log queue capacity
         */
        public int getAccessQueueSize() {
            return accessQueueSize;
        }

        /**
         * @param accessQueueSize bounded access-log queue capacity
         */
        public void setAccessQueueSize(int accessQueueSize) {
            this.accessQueueSize = accessQueueSize;
        }
    }

    /** Servlet request correlation, access-event, and trusted-proxy policy. */
    public static class AccessSettings {
        /** Default order leaves room for security and tracing filters at higher precedence. */
        public static final int DEFAULT_FILTER_ORDER = Integer.MIN_VALUE + 100;

        private boolean enabled = true;
        private String requestIdHeader = "X-Request-ID";
        private boolean responseRequestIdHeader = true;
        private boolean trustForwardedHeaders;
        private boolean includeUserAgent;
        private List<String> trustedProxyCidrs = new ArrayList<String>();
        private int maxForwardedHeaderLength = 8192;
        private int maxForwardedHops = 32;
        private int filterOrder = DEFAULT_FILTER_ORDER;
        private List<String> excludedPaths = new ArrayList<String>(Arrays.asList(
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/prometheus",
            "/favicon.ico"
        ));
        /**
         * @return whether Servlet access logging is enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * @param enabled whether Servlet access logging is enabled
         */
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        /**
         * @return inbound and optional outbound request identifier header
         */
        public String getRequestIdHeader() {
            return requestIdHeader;
        }

        /**
         * @param requestIdHeader syntactically valid HTTP header name
         */
        public void setRequestIdHeader(String requestIdHeader) {
            this.requestIdHeader = requestIdHeader;
        }

        /**
         * @return whether the validated request identifier is copied to the response
         */
        public boolean isResponseRequestIdHeader() {
            return responseRequestIdHeader;
        }

        /**
         * @param responseRequestIdHeader whether to expose the request identifier on responses
         */
        public void setResponseRequestIdHeader(boolean responseRequestIdHeader) {
            this.responseRequestIdHeader = responseRequestIdHeader;
        }

        /**
         * @return whether trusted proxy headers may participate in client-address resolution
         */
        public boolean isTrustForwardedHeaders() {
            return trustForwardedHeaders;
        }

        /**
         * @param trustForwardedHeaders whether to parse proxy headers from trusted direct peers
         */
        public void setTrustForwardedHeaders(boolean trustForwardedHeaders) {
            this.trustForwardedHeaders = trustForwardedHeaders;
        }

        /**
         * @return whether the user-agent header is included in access events
         */
        public boolean isIncludeUserAgent() {
            return includeUserAgent;
        }

        /**
         * @param includeUserAgent whether to include the bounded user-agent value
         */
        public void setIncludeUserAgent(boolean includeUserAgent) {
            this.includeUserAgent = includeUserAgent;
        }

        /**
         * @return mutable trusted CIDR list used by Spring configuration binding
         */
        public List<String> getTrustedProxyCidrs() {
            return trustedProxyCidrs;
        }

        /**
         * @param trustedProxyCidrs trusted IPv4 or IPv6 CIDR ranges
         */
        public void setTrustedProxyCidrs(List<String> trustedProxyCidrs) {
            this.trustedProxyCidrs = copy(trustedProxyCidrs);
        }

        /**
         * @return maximum accepted length of either proxy header
         */
        public int getMaxForwardedHeaderLength() {
            return maxForwardedHeaderLength;
        }

        /**
         * @param maxForwardedHeaderLength maximum accepted header length in characters
         */
        public void setMaxForwardedHeaderLength(int maxForwardedHeaderLength) {
            this.maxForwardedHeaderLength = maxForwardedHeaderLength;
        }

        /**
         * @return maximum number of addresses accepted in a forwarded chain
         */
        public int getMaxForwardedHops() {
            return maxForwardedHops;
        }

        /**
         * @param maxForwardedHops maximum number of proxy-chain addresses
         */
        public void setMaxForwardedHops(int maxForwardedHops) {
            this.maxForwardedHops = maxForwardedHops;
        }

        /**
         * @return Spring filter order for the correlation filter
         */
        public int getFilterOrder() {
            return filterOrder;
        }

        /**
         * @param filterOrder Spring filter order for request correlation
         */
        public void setFilterOrder(int filterOrder) {
            this.filterOrder = filterOrder;
        }

        /**
         * @return mutable path-pattern list excluded from access logging
         */
        public List<String> getExcludedPaths() {
            return excludedPaths;
        }

        /**
         * @param excludedPaths Ant-style request paths excluded from access logging
         */
        public void setExcludedPaths(List<String> excludedPaths) {
            this.excludedPaths = copy(excludedPaths);
        }

        private static List<String> copy(List<String> values) {
            return values == null
                ? new ArrayList<String>()
                : new ArrayList<String>(values);
        }
    }

    /** Authenticated user and governed business identity propagation policy. */
    public static class IdentitySettings {
        /**
         * Default order runs after Spring Security's standard filter-chain registration while
         * remaining before ordinary application filters and controllers.
         */
        public static final int DEFAULT_FILTER_ORDER = -50;

        private boolean enabled = true;
        private int filterOrder = DEFAULT_FILTER_ORDER;

        /**
         * @return whether a registered {@code UniLogIdentityProvider} is applied to HTTP requests
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * @param enabled whether authenticated identity propagation is enabled
         */
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        /**
         * @return Spring filter order for identity resolution
         */
        public int getFilterOrder() {
            return filterOrder;
        }

        /**
         * @param filterOrder filter order; adjust when a custom security chain runs later
         */
        public void setFilterOrder(int filterOrder) {
            this.filterOrder = filterOrder;
        }
    }

    /** Structured field cardinality and value-size limits. */
    public static class SecuritySettings {
        private int maxValueLength = DefaultLogSanitizer.DEFAULT_MAX_VALUE_LENGTH;
        private int maxFieldCount = DefaultLogSanitizer.DEFAULT_MAX_FIELD_COUNT;

        /**
         * @return maximum character length of one sanitized value
         */
        public int getMaxValueLength() {
            return maxValueLength;
        }

        /**
         * @param maxValueLength maximum character length of one sanitized value
         */
        public void setMaxValueLength(int maxValueLength) {
            this.maxValueLength = maxValueLength;
        }

        /**
         * @return maximum number of structured business fields per event
         */
        public int getMaxFieldCount() {
            return maxFieldCount;
        }

        /**
         * @param maxFieldCount maximum number of structured business fields per event
         */
        public void setMaxFieldCount(int maxFieldCount) {
            this.maxFieldCount = maxFieldCount;
        }
    }
}
