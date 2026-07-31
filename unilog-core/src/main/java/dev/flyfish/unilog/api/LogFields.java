/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Immutable collection of explicitly selected application fields attached to one log event.
 *
 * <p>Application code may use only the governed {@code business.*}, {@code application.*}, and
 * {@code labels.*} namespaces. Framework-owned ECS namespaces are intentionally unavailable so a
 * caller cannot replace correlation, HTTP, error, service, or audit metadata.</p>
 *
 * <p>Values are not serialized by this type. The configured log sanitizer converts supported
 * scalar values at publication time and never invokes arbitrary object serialization.</p>
 */
public final class LogFields {
    private static final Pattern KEY_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_.-]{0,127}");
    private static final String[] ALLOWED_PREFIXES = {
        "business.", "application.", "labels."
    };

    private final Map<String, Object> values;

    private LogFields(Map<String, Object> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<String, Object>(values));
    }

    /**
     * Returns an empty immutable field collection.
     *
     * @return empty fields
     */
    public static LogFields empty() {
        return new LogFields(Collections.<String, Object>emptyMap());
    }

    /**
     * Creates fields from alternating key/value arguments.
     *
     * @param keyValues alternating {@link String} or {@link LogFieldName} keys and values
     * @return immutable fields
     * @throws IllegalArgumentException when the number of arguments is odd or a key is invalid
     */
    public static LogFields of(Object... keyValues) {
        if (keyValues == null || keyValues.length == 0) {
            return empty();
        }
        if ((keyValues.length & 1) != 0) {
            throw new IllegalArgumentException("LogFields.of requires alternating key/value pairs");
        }
        Builder builder = builder();
        for (int index = 0; index < keyValues.length; index += 2) {
            builder.put(resolveKey(keyValues[index], index), keyValues[index + 1]);
        }
        return builder.build();
    }

    /**
     * Creates a mutable builder that preserves field insertion order.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the immutable field map in insertion order.
     *
     * @return immutable field values
     */
    public Map<String, Object> asMap() {
        return values;
    }

    static void validateUserKey(String key) {
        if (key == null || !KEY_PATTERN.matcher(key).matches() || key.contains("..")) {
            throw new IllegalArgumentException("Invalid structured log field key: " + key);
        }
        for (String prefix : ALLOWED_PREFIXES) {
            if (key.startsWith(prefix) && key.length() > prefix.length()) {
                return;
            }
        }
        throw new IllegalArgumentException(
            "Structured log fields must use business.*, application.*, or labels.*: " + key
        );
    }

    private static String resolveKey(Object key, int index) {
        if (key instanceof String) {
            return (String) key;
        }
        if (key instanceof LogFieldName) {
            String value = ((LogFieldName) key).value();
            if (value == null) {
                throw new IllegalArgumentException(
                    "LogFieldName at index " + index + " returned null"
                );
            }
            return value;
        }
        throw new IllegalArgumentException(
            "Field key at index " + index + " must be a String or LogFieldName"
        );
    }

    private static Object freezeValue(Object value) {
        if (value instanceof CharSequence && !(value instanceof String)) {
            return value.toString();
        }
        if (value instanceof Date) {
            return new Date(((Date) value).getTime());
        }
        if (value instanceof byte[]) {
            return ((byte[]) value).clone();
        }
        if (value instanceof char[]) {
            return ((char[]) value).clone();
        }
        return value;
    }

    /** Mutable builder for an immutable {@link LogFields} instance. */
    public static final class Builder {
        private final LinkedHashMap<String, Object> values = new LinkedHashMap<String, Object>();

        /**
         * Adds or replaces one application field.
         *
         * @param key governed field key
         * @param value field value; {@code null} values are ignored by the sanitizer
         * @return this builder
         * @throws IllegalArgumentException when the key is invalid or framework-owned
         */
        public Builder put(String key, Object value) {
            validateUserKey(key);
            values.put(key, freezeValue(value));
            return this;
        }

        /**
         * Adds or replaces one application field using a type-safe catalog entry.
         *
         * @param key governed field catalog entry
         * @param value field value; {@code null} values are ignored by the sanitizer
         * @return this builder
         * @throws IllegalArgumentException when the key is {@code null}, invalid, or framework-owned
         */
        public Builder put(LogFieldName key, Object value) {
            if (key == null) {
                throw new IllegalArgumentException("field key must not be null");
            }
            return put(key.value(), value);
        }

        /**
         * Adds all entries from a map using the same validation as {@link #put(String, Object)}.
         *
         * @param fields fields to add; {@code null} is treated as empty
         * @return this builder
         */
        public Builder putAll(Map<String, ?> fields) {
            if (fields != null) {
                for (Map.Entry<String, ?> entry : fields.entrySet()) {
                    put(entry.getKey(), entry.getValue());
                }
            }
            return this;
        }

        /**
         * Creates an immutable snapshot of the current builder state.
         *
         * @return immutable structured fields
         */
        public LogFields build() {
            return values.isEmpty() ? LogFields.empty() : new LogFields(values);
        }
    }
}
