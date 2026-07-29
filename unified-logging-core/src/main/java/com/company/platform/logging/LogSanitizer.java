package com.company.platform.logging;

import java.net.URI;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Converts selected values to bounded single-line MDC strings and masks keys that commonly carry secrets.
 * Unknown objects are never serialized through arbitrary toString implementations.
 */
public final class LogSanitizer {
    public static final int DEFAULT_MAX_VALUE_LENGTH = 8192;
    public static final int DEFAULT_MAX_FIELD_COUNT = 64;
    public static final String REDACTED = "[REDACTED]";

    private static final String[] SENSITIVE_KEY_FRAGMENTS = {
        "authorization", "proxyauthorization", "cookie", "setcookie", "password", "passwd",
        "secret", "token", "apikey", "accesskey", "privatekey", "credential", "sessionid",
        "jsessionid", "otp", "cvv", "bankcard", "idcard"
    };

    private final int maxValueLength;
    private final int maxFieldCount;

    public LogSanitizer() {
        this(DEFAULT_MAX_VALUE_LENGTH, DEFAULT_MAX_FIELD_COUNT);
    }

    public LogSanitizer(int maxValueLength, int maxFieldCount) {
        if (maxValueLength < 128) {
            throw new IllegalArgumentException("maxValueLength must be at least 128");
        }
        if (maxFieldCount < 1) {
            throw new IllegalArgumentException("maxFieldCount must be positive");
        }
        this.maxValueLength = maxValueLength;
        this.maxFieldCount = maxFieldCount;
    }

    public Map<String, String> sanitize(LogFields fields) {
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        if (fields == null) {
            return result;
        }
        int count = 0;
        for (Map.Entry<String, Object> entry : fields.asMap().entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            if (++count > maxFieldCount) {
                throw new IllegalArgumentException("Structured event exceeds maximum field count: " + maxFieldCount);
            }
            result.put(entry.getKey(), sanitizeValue(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    public Map<String, String> sanitizeSystemFields(Map<String, ?> fields) {
        LinkedHashMap<String, String> result = new LinkedHashMap<String, String>();
        if (fields == null) {
            return result;
        }
        int count = 0;
        for (Map.Entry<String, ?> entry : fields.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            if (++count > maxFieldCount) {
                throw new IllegalArgumentException("Structured event exceeds maximum field count: " + maxFieldCount);
            }
            result.put(entry.getKey(), sanitizeValue(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    public String sanitizeText(String value) {
        return bound(singleLine(value));
    }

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
        if (value instanceof UUID || value instanceof URI || value instanceof TemporalAccessor) {
            return bound(String.valueOf(value));
        }
        if (value instanceof Date) {
            return String.valueOf(((Date) value).getTime());
        }
        if (value instanceof Throwable) {
            return "[throwable:" + value.getClass().getName() + "]";
        }
        return "[object:" + value.getClass().getName() + "]";
    }

    public boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "").replace(".", "");
        for (String fragment : SENSITIVE_KEY_FRAGMENTS) {
            if (normalized.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private String singleLine(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '\r' || ch == '\n' || ch == '\t' || ch == '\u2028' || ch == '\u2029'
                || Character.isISOControl(ch)) {
                builder.append(' ');
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    private String bound(String value) {
        if (value.length() <= maxValueLength) {
            return value;
        }
        String suffix = "...[truncated]";
        return value.substring(0, maxValueLength - suffix.length()) + suffix;
    }
}
