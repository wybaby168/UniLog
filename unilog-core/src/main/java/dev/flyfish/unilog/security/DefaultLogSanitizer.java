/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import dev.flyfish.unilog.api.LogFields;

import java.net.URI;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Production sanitizer for structured application, access, and audit fields.
 *
 * <p>The sanitizer neutralizes line separators and control characters, truncates values before
 * they can create oversized events, masks secret-bearing keys, strips credentials and query data
 * from {@link URI} values, and refuses to call arbitrary object {@code toString()} methods.</p>
 *
 * <p>The implementation is immutable and thread-safe.</p>
 */
public final class DefaultLogSanitizer implements LogSanitizer {
    /** Default maximum character count for one field value. */
    public static final int DEFAULT_MAX_VALUE_LENGTH = 8192;
    /** Default maximum number of caller-controlled fields in one event. */
    public static final int DEFAULT_MAX_FIELD_COUNT = 64;
    /** Stable replacement used for classified secret values. */
    public static final String REDACTED = "[REDACTED]";

    private static final int MAX_SUPPORTED_VALUE_LENGTH = 1024 * 1024;
    private static final int MAX_SUPPORTED_FIELD_COUNT = 1024;
    private static final String TRUNCATED_SUFFIX = "...[truncated]";
    private static final String[] SENSITIVE_KEY_FRAGMENTS = {
        "authorization", "proxyauthorization", "cookie", "setcookie", "password", "passwd",
        "secret", "token", "apikey", "accesskey", "privatekey", "credential", "sessionid",
        "jsessionid", "otp", "cvv", "bankcard", "idcard"
    };

    private final int maxValueLength;
    private final int maxFieldCount;

    /** Creates a sanitizer using the production defaults. */
    public DefaultLogSanitizer() {
        this(DEFAULT_MAX_VALUE_LENGTH, DEFAULT_MAX_FIELD_COUNT);
    }

    /**
     * Creates a sanitizer with explicit event-size limits.
     *
     * @param maxValueLength maximum characters retained for one value
     * @param maxFieldCount maximum non-null application fields accepted in one event
     * @throws IllegalArgumentException when a limit is outside the supported range
     */
    public DefaultLogSanitizer(int maxValueLength, int maxFieldCount) {
        if (maxValueLength < 128 || maxValueLength > MAX_SUPPORTED_VALUE_LENGTH) {
            throw new IllegalArgumentException(
                "maxValueLength must be between 128 and " + MAX_SUPPORTED_VALUE_LENGTH
            );
        }
        if (maxFieldCount < 1 || maxFieldCount > MAX_SUPPORTED_FIELD_COUNT) {
            throw new IllegalArgumentException(
                "maxFieldCount must be between 1 and " + MAX_SUPPORTED_FIELD_COUNT
            );
        }
        this.maxValueLength = maxValueLength;
        this.maxFieldCount = maxFieldCount;
    }

    /** {@inheritDoc} */
    @Override
    public Map<String, String> sanitize(LogFields fields) {
        if (fields == null || fields.asMap().isEmpty()) {
            return new LinkedHashMap<String, String>();
        }
        return sanitizeEntries(fields.asMap(), "Structured event");
    }

    /** {@inheritDoc} */
    @Override
    public Map<String, String> sanitizeSystemFields(Map<String, ?> fields) {
        if (fields == null || fields.isEmpty()) {
            return new LinkedHashMap<String, String>();
        }
        return sanitizeEntries(fields, "Framework event");
    }

    /** {@inheritDoc} */
    @Override
    public String sanitizeText(String value) {
        if (value == null) {
            return "null";
        }
        if (value.length() <= maxValueLength) {
            return singleLine(value, value.length(), false);
        }
        int contentLimit = maxValueLength - TRUNCATED_SUFFIX.length();
        return singleLine(value, contentLimit, true);
    }

    /** {@inheritDoc} */
    @Override
    public String sanitizeValue(String key, Object value) {
        if (isSensitiveKey(key)) {
            return REDACTED;
        }
        if (value == null) {
            return "null";
        }
        if (value instanceof char[]) {
            return REDACTED;
        }
        if (value instanceof byte[]) {
            return "[binary:" + ((byte[]) value).length + " bytes]";
        }
        if (value instanceof CharSequence || value instanceof Character) {
            return sanitizeText(String.valueOf(value));
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>) {
            return bound(String.valueOf(value));
        }
        if (value instanceof URI) {
            return sanitizeUri((URI) value);
        }
        if (value instanceof UUID || value instanceof TemporalAccessor) {
            return bound(String.valueOf(value));
        }
        if (value instanceof Date) {
            return String.valueOf(((Date) value).getTime());
        }
        if (value instanceof Throwable) {
            return "[throwable:" + safeTypeName(value) + "]";
        }
        return "[object:" + safeTypeName(value) + "]";
    }

    /** {@inheritDoc} */
    @Override
    public boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.toLowerCase(Locale.ROOT)
            .replace("_", "")
            .replace("-", "")
            .replace(".", "");
        for (String fragment : SENSITIVE_KEY_FRAGMENTS) {
            if (normalized.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, String> sanitizeEntries(Map<String, ?> fields, String eventType) {
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        int count = 0;
        for (Map.Entry<String, ?> entry : fields.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            count++;
            if (count > maxFieldCount) {
                throw new IllegalArgumentException(
                    eventType + " exceeds maximum field count: " + maxFieldCount
                );
            }
            result.put(entry.getKey(), sanitizeValue(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    private String singleLine(String value, int contentLimit, boolean truncated) {
        StringBuilder builder = new StringBuilder(
            truncated ? maxValueLength : Math.min(value.length(), maxValueLength)
        );
        int length = Math.min(value.length(), contentLimit);
        /*
         * String limits are expressed in UTF-16 code units for compatibility with the public
         * configuration.  A supplementary Unicode code point (for example, an emoji) occupies
         * two units, so a raw substring-style boundary can otherwise retain only the leading
         * surrogate.  Keeping the pair intact prevents malformed JSON and replacement characters
         * in downstream collectors while still enforcing the configured upper bound.
         */
        if (length > 0
            && length < value.length()
            && Character.isHighSurrogate(value.charAt(length - 1))
            && Character.isLowSurrogate(value.charAt(length))) {
            length--;
        }
        for (int index = 0; index < length; index++) {
            char character = value.charAt(index);
            if (isUnsafeTextCharacter(character)) {
                builder.append(' ');
            } else {
                builder.append(character);
            }
        }
        if (truncated) {
            builder.append(TRUNCATED_SUFFIX);
        }
        return builder.toString();
    }

    private boolean isUnsafeTextCharacter(char value) {
        return value == '\r'
            || value == '\n'
            || value == '\t'
            || value == '\u2028'
            || value == '\u2029'
            || Character.isISOControl(value)
            || isBidirectionalControl(value);
    }

    private String sanitizeUri(URI uri) {
        StringBuilder builder = new StringBuilder();
        if (uri.getScheme() != null) {
            builder.append(uri.getScheme()).append(':');
        }
        if (uri.getHost() != null) {
            builder.append("//");
            String host = uri.getHost();
            if (host.indexOf(':') >= 0 && !host.startsWith("[")) {
                builder.append('[').append(host).append(']');
            } else {
                builder.append(host);
            }
            if (uri.getPort() >= 0) {
                builder.append(':').append(uri.getPort());
            }
        }
        if (uri.getRawPath() != null) {
            builder.append(uri.getRawPath());
        }
        String result = builder.toString();
        return sanitizeText(result.isEmpty() ? "/" : result);
    }

    private boolean isBidirectionalControl(char value) {
        int codePoint = value;
        return codePoint == 0x061C
            || codePoint == 0x200E
            || codePoint == 0x200F
            || (codePoint >= 0x202A && codePoint <= 0x202E)
            || (codePoint >= 0x2066 && codePoint <= 0x2069);
    }

    private String bound(String value) {
        return value.length() <= maxValueLength ? value : sanitizeText(value);
    }

    private String safeTypeName(Object value) {
        String simpleName = value.getClass().getSimpleName();
        return simpleName == null || simpleName.isEmpty() ? "unknown" : simpleName;
    }
}
