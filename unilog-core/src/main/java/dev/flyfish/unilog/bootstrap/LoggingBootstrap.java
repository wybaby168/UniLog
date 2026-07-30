/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.bootstrap;

import dev.flyfish.unilog.config.LoggingBackend;
import dev.flyfish.unilog.config.LoggingMode;
import dev.flyfish.unilog.internal.LoggingConstants;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Resolves early logging configuration without depending on a Spring Boot generation.
 *
 * <p>The resolver runs before the logging system is initialized. It validates high-risk settings,
 * derives safe service and dataset identifiers, selects exactly one backend, and produces the
 * system properties consumed by the shared Logback and Log4j2 configuration files.</p>
 */
public final class LoggingBootstrap {
    private static final Pattern FILE_SIZE = Pattern.compile("[1-9][0-9]{0,9}(?:KB|MB|GB)");
    private static final Set<String> ROOT_LEVELS = Collections.unmodifiableSet(
        new HashSet<String>(Arrays.asList("ALL", "TRACE", "DEBUG", "INFO", "WARN", "ERROR", "OFF"))
    );

    private LoggingBootstrap() {
    }

    /** Minimal property source abstraction used during pre-Spring bootstrap. */
    public interface PropertyLookup {
        /**
         * Returns a property value or {@code null} when it is not configured.
         *
         * @param key canonical property key
         * @return configured value or {@code null}
         */
        String get(String key);
    }

    /**
     * Resolves the effective mode, backend, logging configuration, and backend system properties.
     *
     * @param properties property lookup available during early application bootstrap
     * @param activeProfiles active Spring profiles, or {@code null}
     * @param classLoader application class loader used for backend detection
     * @return immutable bootstrap result
     * @throws IllegalArgumentException when a configured value is invalid
     * @throws IllegalStateException when the runtime logging backend is missing or ambiguous
     */
    public static Result resolve(PropertyLookup properties,
                                 String[] activeProfiles,
                                 ClassLoader classLoader) {
        if (properties == null) {
            throw new IllegalArgumentException("properties must not be null");
        }

        LoggingMode requestedMode = LoggingMode.parse(properties.get("flyfish.unilog.mode"));
        LoggingMode mode = requestedMode == LoggingMode.AUTO
            ? defaultMode(activeProfiles)
            : requestedMode;
        LoggingBackend backend = BackendDetector.detect(
            LoggingBackend.parse(properties.get("flyfish.unilog.backend")),
            classLoader
        );

        String serviceName = boundedText(
            "spring.application.name",
            properties.get("spring.application.name"),
            "unknown-service",
            256
        );
        String serviceVersion = boundedText(
            "flyfish.unilog.service-version",
            firstNonBlank(
                properties.get("flyfish.unilog.service-version"),
                properties.get("info.app.version")
            ),
            "unknown",
            128
        );
        String environment = boundedText(
            "flyfish.unilog.environment",
            firstNonBlank(
                properties.get("flyfish.unilog.environment"),
                firstProfile(activeProfiles)
            ),
            "default",
            128
        );
        String nodeName = boundedText(
            "flyfish.unilog.node-name",
            firstNonBlank(
                properties.get("flyfish.unilog.node-name"),
                properties.get("HOSTNAME"),
                properties.get("COMPUTERNAME")
            ),
            "unknown-node",
            256
        );

        int retentionDays = positiveInt(
            properties.get("flyfish.unilog.retention-days"),
            186,
            1,
            3650,
            "retention-days"
        );
        int applicationQueueSize = positiveInt(
            properties.get("flyfish.unilog.async.application-queue-size"),
            8192,
            128,
            1000000,
            "async.application-queue-size"
        );
        int accessQueueSize = positiveInt(
            properties.get("flyfish.unilog.async.access-queue-size"),
            16384,
            128,
            1000000,
            "async.access-queue-size"
        );

        String configuredLogBase = properties.get("flyfish.unilog.file.base-dir");
        String logBase = firstNonBlank(
            configuredLogBase,
            "./logs/" + safePathSegment(serviceName) + "/" + safePathSegment(nodeName)
        );
        validatePath(logBase);

        LinkedHashMap<String, String> systemProperties = new LinkedHashMap<String, String>();
        systemProperties.put(LoggingConstants.SYS_SERVICE_NAME, serviceName);
        systemProperties.put(
            LoggingConstants.SYS_EVENT_DATASET_PREFIX,
            safeDatasetPrefix(serviceName)
        );
        systemProperties.put(LoggingConstants.SYS_SERVICE_VERSION, serviceVersion);
        systemProperties.put(LoggingConstants.SYS_SERVICE_ENVIRONMENT, environment);
        systemProperties.put(LoggingConstants.SYS_SERVICE_NODE_NAME, nodeName);
        systemProperties.put(LoggingConstants.SYS_LOG_BASE, logBase);
        systemProperties.put(LoggingConstants.SYS_RETENTION_DAYS, String.valueOf(retentionDays));
        systemProperties.put(LoggingConstants.SYS_RETENTION_PERIOD, "P" + retentionDays + "D");
        systemProperties.put(
            LoggingConstants.SYS_ROOT_LEVEL,
            rootLevel(firstNonBlank(
                properties.get("flyfish.unilog.root-level"),
                properties.get("logging.level.root"),
                "INFO"
            ))
        );
        systemProperties.put(
            LoggingConstants.SYS_APP_MAX_FILE_SIZE,
            fileSize(
                properties.get("flyfish.unilog.file.application.max-file-size"),
                "100MB",
                "file.application.max-file-size"
            )
        );
        systemProperties.put(
            LoggingConstants.SYS_ACCESS_MAX_FILE_SIZE,
            fileSize(
                properties.get("flyfish.unilog.file.access.max-file-size"),
                "200MB",
                "file.access.max-file-size"
            )
        );
        systemProperties.put(
            LoggingConstants.SYS_AUDIT_MAX_FILE_SIZE,
            fileSize(
                properties.get("flyfish.unilog.file.audit.max-file-size"),
                "100MB",
                "file.audit.max-file-size"
            )
        );
        systemProperties.put(
            LoggingConstants.SYS_APP_TOTAL_SIZE_CAP,
            fileSize(
                properties.get("flyfish.unilog.file.application.total-size-cap"),
                "20GB",
                "file.application.total-size-cap"
            )
        );
        systemProperties.put(
            LoggingConstants.SYS_ACCESS_TOTAL_SIZE_CAP,
            fileSize(
                properties.get("flyfish.unilog.file.access.total-size-cap"),
                "40GB",
                "file.access.total-size-cap"
            )
        );
        systemProperties.put(
            LoggingConstants.SYS_AUDIT_TOTAL_SIZE_CAP,
            fileSize(
                properties.get("flyfish.unilog.file.audit.total-size-cap"),
                "20GB",
                "file.audit.total-size-cap"
            )
        );
        systemProperties.put(
            LoggingConstants.SYS_APP_QUEUE_SIZE,
            String.valueOf(applicationQueueSize)
        );
        systemProperties.put(
            LoggingConstants.SYS_ACCESS_QUEUE_SIZE,
            String.valueOf(accessQueueSize)
        );

        String backendDirectory = backend == LoggingBackend.LOGBACK ? "logback" : "log4j2";
        String configurationLocation =
            "classpath:unilog/" + backendDirectory + "/" + mode.resourceName() + ".xml";
        boolean forceConfiguration = strictBoolean(
            properties.get("flyfish.unilog.force-config"),
            false,
            "force-config"
        );
        return new Result(
            mode,
            backend,
            configurationLocation,
            forceConfiguration,
            systemProperties
        );
    }

    private static LoggingMode defaultMode(String[] activeProfiles) {
        if (activeProfiles != null) {
            for (String profile : activeProfiles) {
                if (profile == null) {
                    continue;
                }
                String value = profile.trim().toLowerCase(Locale.ROOT);
                if ("local".equals(value)
                    || "dev".equals(value)
                    || "development".equals(value)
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

    private static int positiveInt(String value,
                                   int fallback,
                                   int minimum,
                                   int maximum,
                                   String propertyName) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed < minimum || parsed > maximum) {
                throw new NumberFormatException("outside supported range");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                "Invalid flyfish.unilog." + propertyName + ": expected "
                    + minimum + ".." + maximum + " but was " + value,
                ex
            );
        }
    }

    private static String rootLevel(String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ROOT_LEVELS.contains(normalized)) {
            throw new IllegalArgumentException(
                "Invalid root log level '" + value
                    + "'; use ALL, TRACE, DEBUG, INFO, WARN, ERROR, or OFF"
            );
        }
        return normalized;
    }

    private static String fileSize(String value, String fallback, String propertyName) {
        String normalized = firstNonBlank(value, fallback).toUpperCase(Locale.ROOT).replace(" ", "");
        if (!FILE_SIZE.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "Invalid flyfish.unilog." + propertyName
                    + ": use a positive integer followed by KB, MB, or GB"
            );
        }
        return normalized;
    }

    private static boolean strictBoolean(String value,
                                         boolean fallback,
                                         String propertyName) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        if ("true".equalsIgnoreCase(value.trim())) {
            return true;
        }
        if ("false".equalsIgnoreCase(value.trim())) {
            return false;
        }
        throw new IllegalArgumentException(
            "Invalid flyfish.unilog." + propertyName + ": expected true or false"
        );
    }

    private static String boundedText(String propertyName,
                                      String value,
                                      String fallback,
                                      int maximumLength) {
        String selected = firstNonBlank(value, fallback);
        if (selected.length() > maximumLength) {
            throw new IllegalArgumentException(
                propertyName + " must not exceed " + maximumLength + " characters"
            );
        }
        for (int index = 0; index < selected.length(); index++) {
            char character = selected.charAt(index);
            if (Character.isISOControl(character) || character == '\u2028' || character == '\u2029') {
                throw new IllegalArgumentException(propertyName + " must be a single line");
            }
        }
        return selected;
    }

    private static void validatePath(String path) {
        if (path.length() > 4096) {
            throw new IllegalArgumentException("flyfish.unilog.file.base-dir is too long");
        }
        for (int index = 0; index < path.length(); index++) {
            if (Character.isISOControl(path.charAt(index))) {
                throw new IllegalArgumentException(
                    "flyfish.unilog.file.base-dir must not contain control characters"
                );
            }
        }
    }

    private static String safeDatasetPrefix(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(Math.min(normalized.length(), 100));
        for (int index = 0; index < normalized.length() && result.length() < 100; index++) {
            char character = normalized.charAt(index);
            if ((character >= 'a' && character <= 'z')
                || (character >= '0' && character <= '9')
                || character == '-'
                || character == '_') {
                result.append(character);
            } else if (character == '.' || Character.isWhitespace(character)) {
                appendSeparator(result, '-');
            } else {
                appendSeparator(result, '_');
            }
        }
        trimSeparators(result);
        return result.length() == 0 ? "unknown-service" : result.toString();
    }

    private static void appendSeparator(StringBuilder result, char separator) {
        if (result.length() > 0) {
            char previous = result.charAt(result.length() - 1);
            if (previous != '-' && previous != '_') {
                result.append(separator);
            }
        }
    }

    private static void trimSeparators(StringBuilder result) {
        while (result.length() > 0) {
            char last = result.charAt(result.length() - 1);
            if (last != '-' && last != '_') {
                return;
            }
            result.setLength(result.length() - 1);
        }
    }

    private static String safePathSegment(String value) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if ((character >= 'a' && character <= 'z')
                || (character >= 'A' && character <= 'Z')
                || (character >= '0' && character <= '9')
                || character == '-'
                || character == '_'
                || character == '.') {
                result.append(character);
            } else {
                result.append('_');
            }
        }
        String normalized = result.toString();
        return normalized.isEmpty() || ".".equals(normalized) || "..".equals(normalized)
            ? "unknown"
            : normalized;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    /** Immutable result consumed by Spring Boot environment post-processors. */
    public static final class Result {
        private final LoggingMode mode;
        private final LoggingBackend backend;
        private final String configurationLocation;
        private final boolean forceConfiguration;
        private final Map<String, String> systemProperties;

        private Result(LoggingMode mode,
                       LoggingBackend backend,
                       String configurationLocation,
                       boolean forceConfiguration,
                       Map<String, String> systemProperties) {
            this.mode = mode;
            this.backend = backend;
            this.configurationLocation = configurationLocation;
            this.forceConfiguration = forceConfiguration;
            this.systemProperties = Collections.unmodifiableMap(
                new LinkedHashMap<String, String>(systemProperties)
            );
        }

        /**
         * @return resolved non-automatic output mode
         */
        public LoggingMode getMode() {
            return mode;
        }

        /**
         * @return resolved concrete logging backend
         */
        public LoggingBackend getBackend() {
            return backend;
        }

        /**
         * @return classpath location of the backend configuration
         */
        public String getConfigurationLocation() {
            return configurationLocation;
        }

        /**
         * @return whether UniLog should replace an explicitly configured logging file
         */
        public boolean isForceConfiguration() {
            return forceConfiguration;
        }

        /**
         * @return immutable system properties consumed by backend configuration
         */
        public Map<String, String> getSystemProperties() {
            return systemProperties;
        }
    }
}
