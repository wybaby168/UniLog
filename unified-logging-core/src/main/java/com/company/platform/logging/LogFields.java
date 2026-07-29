package com.company.platform.logging;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Immutable, explicitly selected fields attached to one structured event. */
public final class LogFields {
    private static final Pattern KEY_PATTERN = Pattern.compile("[a-z0-9@][a-z0-9_.-]{0,127}");
    private static final String[] RESERVED_PREFIXES = {
        "log.", "service.", "ecs.", "host.", "process.", "thread.", "agent.",
        "observer.", "cloud.", "container.", "orchestrator.", "event.", "error.",
        "trace.", "span.", "transaction.", "application.logging."
    };

    private final Map<String, Object> values;

    private LogFields(Map<String, Object> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<String, Object>(values));
    }

    public static LogFields empty() {
        return new LogFields(Collections.<String, Object>emptyMap());
    }

    public static LogFields of(Object... keyValues) {
        if (keyValues == null || keyValues.length == 0) {
            return empty();
        }
        if ((keyValues.length & 1) != 0) {
            throw new IllegalArgumentException("LogFields.of requires alternating key/value pairs");
        }
        Builder builder = builder();
        for (int i = 0; i < keyValues.length; i += 2) {
            Object key = keyValues[i];
            if (!(key instanceof String)) {
                throw new IllegalArgumentException("Field key at index " + i + " must be a String");
            }
            builder.put((String) key, keyValues[i + 1]);
        }
        return builder.build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public Map<String, Object> asMap() {
        return values;
    }

    static void validateUserKey(String key) {
        if (key == null || !KEY_PATTERN.matcher(key).matches() || key.contains("..")) {
            throw new IllegalArgumentException("Invalid structured log field key: " + key);
        }
        if ("@timestamp".equals(key) || "message".equals(key) || "request.id".equals(key)) {
            throw new IllegalArgumentException("Field is managed by the logging framework: " + key);
        }
        for (String prefix : RESERVED_PREFIXES) {
            if (key.startsWith(prefix)) {
                throw new IllegalArgumentException("Field namespace is reserved by the logging framework: " + key);
            }
        }
    }

    public static final class Builder {
        private final LinkedHashMap<String, Object> values = new LinkedHashMap<String, Object>();

        public Builder put(String key, Object value) {
            validateUserKey(key);
            values.put(key, value);
            return this;
        }

        public Builder putAll(Map<String, ?> fields) {
            if (fields != null) {
                for (Map.Entry<String, ?> entry : fields.entrySet()) {
                    put(entry.getKey(), entry.getValue());
                }
            }
            return this;
        }

        public LogFields build() {
            return new LogFields(values);
        }
    }
}
