package com.company.platform.logging;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Spring-independent settings model used by both Boot compatibility lines. */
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
    private SecuritySettings security = new SecuritySettings();

    public LoggingMode getMode() { return mode; }
    public void setMode(LoggingMode mode) { this.mode = mode == null ? LoggingMode.AUTO : mode; }
    public LoggingBackend getBackend() { return backend; }
    public void setBackend(LoggingBackend backend) { this.backend = backend == null ? LoggingBackend.AUTO : backend; }
    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }
    public String getServiceVersion() { return serviceVersion; }
    public void setServiceVersion(String serviceVersion) { this.serviceVersion = serviceVersion; }
    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }
    public String getRootLevel() { return rootLevel; }
    public void setRootLevel(String rootLevel) { this.rootLevel = rootLevel; }
    public int getRetentionDays() { return retentionDays; }
    public void setRetentionDays(int retentionDays) { this.retentionDays = retentionDays; }
    public boolean isForceConfig() { return forceConfig; }
    public void setForceConfig(boolean forceConfig) { this.forceConfig = forceConfig; }
    public FileSettings getFile() { return file; }
    public void setFile(FileSettings file) { this.file = file == null ? new FileSettings() : file; }
    public AsyncSettings getAsync() { return async; }
    public void setAsync(AsyncSettings async) { this.async = async == null ? new AsyncSettings() : async; }
    public AccessSettings getAccess() { return access; }
    public void setAccess(AccessSettings access) { this.access = access == null ? new AccessSettings() : access; }
    public SecuritySettings getSecurity() { return security; }
    public void setSecurity(SecuritySettings security) { this.security = security == null ? new SecuritySettings() : security; }

    public static class FileSettings {
        private String baseDir;
        private ChannelSettings application = new ChannelSettings("100MB", "20GB");
        private ChannelSettings access = new ChannelSettings("200MB", "40GB");
        private ChannelSettings audit = new ChannelSettings("100MB", "20GB");
        public String getBaseDir() { return baseDir; }
        public void setBaseDir(String baseDir) { this.baseDir = baseDir; }
        public ChannelSettings getApplication() { return application; }
        public void setApplication(ChannelSettings value) { this.application = value == null ? new ChannelSettings("100MB", "20GB") : value; }
        public ChannelSettings getAccess() { return access; }
        public void setAccess(ChannelSettings value) { this.access = value == null ? new ChannelSettings("200MB", "40GB") : value; }
        public ChannelSettings getAudit() { return audit; }
        public void setAudit(ChannelSettings value) { this.audit = value == null ? new ChannelSettings("100MB", "20GB") : value; }
    }

    public static class ChannelSettings {
        private String maxFileSize;
        private String totalSizeCap;
        public ChannelSettings() { }
        public ChannelSettings(String maxFileSize, String totalSizeCap) {
            this.maxFileSize = maxFileSize;
            this.totalSizeCap = totalSizeCap;
        }
        public String getMaxFileSize() { return maxFileSize; }
        public void setMaxFileSize(String maxFileSize) { this.maxFileSize = maxFileSize; }
        public String getTotalSizeCap() { return totalSizeCap; }
        public void setTotalSizeCap(String totalSizeCap) { this.totalSizeCap = totalSizeCap; }
    }

    public static class AsyncSettings {
        private int applicationQueueSize = 8192;
        private int accessQueueSize = 16384;
        public int getApplicationQueueSize() { return applicationQueueSize; }
        public void setApplicationQueueSize(int value) { this.applicationQueueSize = value; }
        public int getAccessQueueSize() { return accessQueueSize; }
        public void setAccessQueueSize(int value) { this.accessQueueSize = value; }
    }

    public static class AccessSettings {
        private boolean enabled = true;
        private String requestIdHeader = "X-Request-ID";
        private boolean responseRequestIdHeader = true;
        private boolean trustForwardedHeaders;
        private boolean includeUserAgent;
        private int filterOrder = -2147483548;
        private List<String> excludedPaths = new ArrayList<String>(Arrays.asList(
            "/actuator/health", "/actuator/health/**", "/actuator/prometheus", "/favicon.ico"
        ));
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getRequestIdHeader() { return requestIdHeader; }
        public void setRequestIdHeader(String value) { this.requestIdHeader = value; }
        public boolean isResponseRequestIdHeader() { return responseRequestIdHeader; }
        public void setResponseRequestIdHeader(boolean value) { this.responseRequestIdHeader = value; }
        public boolean isTrustForwardedHeaders() { return trustForwardedHeaders; }
        public void setTrustForwardedHeaders(boolean value) { this.trustForwardedHeaders = value; }
        public boolean isIncludeUserAgent() { return includeUserAgent; }
        public void setIncludeUserAgent(boolean value) { this.includeUserAgent = value; }
        public int getFilterOrder() { return filterOrder; }
        public void setFilterOrder(int value) { this.filterOrder = value; }
        public List<String> getExcludedPaths() { return excludedPaths; }
        public void setExcludedPaths(List<String> value) { this.excludedPaths = value == null ? new ArrayList<String>() : value; }
    }

    public static class SecuritySettings {
        private int maxValueLength = LogSanitizer.DEFAULT_MAX_VALUE_LENGTH;
        private int maxFieldCount = LogSanitizer.DEFAULT_MAX_FIELD_COUNT;
        public int getMaxValueLength() { return maxValueLength; }
        public void setMaxValueLength(int value) { this.maxValueLength = value; }
        public int getMaxFieldCount() { return maxFieldCount; }
        public void setMaxFieldCount(int value) { this.maxFieldCount = value; }
    }
}
