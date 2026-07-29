package com.company.platform.logging;

/** Stable logger names, field names, and system-property keys used by the framework. */
public final class LoggingConstants {
    public static final String ACCESS_LOGGER_NAME = "UNIFIED_ACCESS";
    public static final String AUDIT_LOGGER_NAME = "UNIFIED_AUDIT";
    public static final String SCHEMA_VERSION = "1.0";

    public static final String FIELD_EVENT_ACTION = "event.action";
    public static final String FIELD_EVENT_OUTCOME = "event.outcome";
    public static final String FIELD_EVENT_KIND = "event.kind";
    public static final String FIELD_REQUEST_ID = "request.id";
    public static final String FIELD_TRACE_ID = "trace.id";
    public static final String FIELD_SPAN_ID = "span.id";
    public static final String FIELD_ERROR_CODE = "error.code";

    public static final String SYS_SERVICE_NAME = "ULOG_SERVICE_NAME";
    public static final String SYS_SERVICE_VERSION = "ULOG_SERVICE_VERSION";
    public static final String SYS_SERVICE_ENVIRONMENT = "ULOG_SERVICE_ENVIRONMENT";
    public static final String SYS_SERVICE_NODE_NAME = "ULOG_SERVICE_NODE_NAME";
    public static final String SYS_LOG_BASE = "ULOG_LOG_BASE";
    public static final String SYS_RETENTION_DAYS = "ULOG_RETENTION_DAYS";
    public static final String SYS_RETENTION_PERIOD = "ULOG_RETENTION_PERIOD";
    public static final String SYS_ROOT_LEVEL = "ULOG_ROOT_LEVEL";
    public static final String SYS_APP_MAX_FILE_SIZE = "ULOG_APP_MAX_FILE_SIZE";
    public static final String SYS_ACCESS_MAX_FILE_SIZE = "ULOG_ACCESS_MAX_FILE_SIZE";
    public static final String SYS_AUDIT_MAX_FILE_SIZE = "ULOG_AUDIT_MAX_FILE_SIZE";
    public static final String SYS_APP_TOTAL_SIZE_CAP = "ULOG_APP_TOTAL_SIZE_CAP";
    public static final String SYS_ACCESS_TOTAL_SIZE_CAP = "ULOG_ACCESS_TOTAL_SIZE_CAP";
    public static final String SYS_AUDIT_TOTAL_SIZE_CAP = "ULOG_AUDIT_TOTAL_SIZE_CAP";
    public static final String SYS_APP_QUEUE_SIZE = "ULOG_APP_QUEUE_SIZE";
    public static final String SYS_ACCESS_QUEUE_SIZE = "ULOG_ACCESS_QUEUE_SIZE";

    private LoggingConstants() {
    }
}
