package com.company.platform.logging;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Resolves early logging configuration without depending on a particular Spring Boot generation. */
public final class LoggingBootstrap {
    private LoggingBootstrap() {
    }

    public interface PropertyLookup {
        String get(String key);
    }

    public static Result resolve(PropertyLookup properties, String[] activeProfiles, ClassLoader classLoader) {
        LoggingMode requestedMode = LoggingMode.parse(properties.get("company.logging.mode"));
        LoggingMode mode = requestedMode == LoggingMode.AUTO ? defaultMode(activeProfiles) : requestedMode;
        LoggingBackend backend = BackendDetector.detect(
            LoggingBackend.parse(properties.get("company.logging.backend")), classLoader
        );

        String serviceName = firstNonBlank(properties.get("spring.application.name"), "unknown-service");
        String serviceVersion = firstNonBlank(
            properties.get("company.logging.service-version"),
            properties.get("info.app.version"),
            "unknown"
        );
        String environment = firstNonBlank(
            properties.get("company.logging.environment"),
            firstProfile(activeProfiles),
            "default"
        );
        String nodeName = firstNonBlank(
            properties.get("company.logging.node-name"),
            properties.get("HOSTNAME"),
            properties.get("COMPUTERNAME"),
            "unknown-node"
        );
        int retentionDays = positiveInt(properties.get("company.logging.retention-days"), 186, "retention-days");
        if (retentionDays > 3650) {
            throw new IllegalArgumentException("company.logging.retention-days must not exceed 3650");
        }
        int appQueue = positiveInt(properties.get("company.logging.async.application-queue-size"), 8192,
            "async.application-queue-size");
        int accessQueue = positiveInt(properties.get("company.logging.async.access-queue-size"), 16384,
            "async.access-queue-size");

        String logBase = firstNonBlank(
            properties.get("company.logging.file.base-dir"),
            "./logs/" + safePathSegment(serviceName) + "/" + safePathSegment(nodeName)
        );

        LinkedHashMap<String, String> system = new LinkedHashMap<String, String>();
        system.put(LoggingConstants.SYS_SERVICE_NAME, serviceName);
        system.put(LoggingConstants.SYS_SERVICE_VERSION, serviceVersion);
        system.put(LoggingConstants.SYS_SERVICE_ENVIRONMENT, environment);
        system.put(LoggingConstants.SYS_SERVICE_NODE_NAME, nodeName);
        system.put(LoggingConstants.SYS_LOG_BASE, logBase);
        system.put(LoggingConstants.SYS_RETENTION_DAYS, String.valueOf(retentionDays));
        system.put(LoggingConstants.SYS_RETENTION_PERIOD, "P" + retentionDays + "D");
        system.put(LoggingConstants.SYS_ROOT_LEVEL, firstNonBlank(
            properties.get("company.logging.root-level"), properties.get("logging.level.root"), "INFO"
        ).toUpperCase(Locale.ROOT));
        system.put(LoggingConstants.SYS_APP_MAX_FILE_SIZE, firstNonBlank(
            properties.get("company.logging.file.application.max-file-size"), "100MB"));
        system.put(LoggingConstants.SYS_ACCESS_MAX_FILE_SIZE, firstNonBlank(
            properties.get("company.logging.file.access.max-file-size"), "200MB"));
        system.put(LoggingConstants.SYS_AUDIT_MAX_FILE_SIZE, firstNonBlank(
            properties.get("company.logging.file.audit.max-file-size"), "100MB"));
        system.put(LoggingConstants.SYS_APP_TOTAL_SIZE_CAP, firstNonBlank(
            properties.get("company.logging.file.application.total-size-cap"), "20GB"));
        system.put(LoggingConstants.SYS_ACCESS_TOTAL_SIZE_CAP, firstNonBlank(
            properties.get("company.logging.file.access.total-size-cap"), "40GB"));
        system.put(LoggingConstants.SYS_AUDIT_TOTAL_SIZE_CAP, firstNonBlank(
            properties.get("company.logging.file.audit.total-size-cap"), "20GB"));
        system.put(LoggingConstants.SYS_APP_QUEUE_SIZE, String.valueOf(appQueue));
        system.put(LoggingConstants.SYS_ACCESS_QUEUE_SIZE, String.valueOf(accessQueue));

        String backendDirectory = backend == LoggingBackend.LOGBACK ? "logback" : "log4j2";
        String location = "classpath:unified-logging/" + backendDirectory + "/" + mode.resourceName() + ".xml";
        boolean force = Boolean.parseBoolean(firstNonBlank(properties.get("company.logging.force-config"), "false"));
        return new Result(mode, backend, location, force, system);
    }

    private static LoggingMode defaultMode(String[] activeProfiles) {
        if (activeProfiles != null) {
            for (String profile : activeProfiles) {
                if (profile == null) {
                    continue;
                }
                String value = profile.trim().toLowerCase(Locale.ROOT);
                if ("local".equals(value) || "dev".equals(value) || "development".equals(value)
                    || "test".equals(value)) {
                    return LoggingMode.LOCAL;
                }
            }
        }
        return LoggingMode.CONSOLE;
    }

    private static String firstProfile(String[] activeProfiles) {
        if (activeProfiles == null) {
            return null;
        }
        for (String profile : activeProfiles) {
            if (profile != null && !profile.trim().isEmpty()) {
                return profile.trim();
            }
        }
        return null;
    }

    private static int positiveInt(String value, int fallback, String propertyName) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed < 1) {
                throw new NumberFormatException("not positive");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid company.logging." + propertyName + ": " + value, ex);
        }
    }

    private static String safePathSegment(String value) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')
                || ch == '-' || ch == '_' || ch == '.') {
                result.append(ch);
            } else {
                result.append('_');
            }
        }
        String normalized = result.toString();
        return normalized.isEmpty() || ".".equals(normalized) || "..".equals(normalized)
            ? "unknown" : normalized;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    public static final class Result {
        private final LoggingMode mode;
        private final LoggingBackend backend;
        private final String configurationLocation;
        private final boolean forceConfiguration;
        private final Map<String, String> systemProperties;

        private Result(LoggingMode mode, LoggingBackend backend, String configurationLocation,
                       boolean forceConfiguration, Map<String, String> systemProperties) {
            this.mode = mode;
            this.backend = backend;
            this.configurationLocation = configurationLocation;
            this.forceConfiguration = forceConfiguration;
            this.systemProperties = Collections.unmodifiableMap(new LinkedHashMap<String, String>(systemProperties));
        }

        public LoggingMode getMode() { return mode; }
        public LoggingBackend getBackend() { return backend; }
        public String getConfigurationLocation() { return configurationLocation; }
        public boolean isForceConfiguration() { return forceConfiguration; }
        public Map<String, String> getSystemProperties() { return systemProperties; }
    }
}
