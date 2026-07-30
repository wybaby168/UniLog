/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sanitized immutable audit entry delivered to an {@link AppendOnlyAuditSink}.
 *
 * <p>The map uses the same dotted ECS and UniLog keys as local JSON output and includes an explicit
 * UTC {@code @timestamp}. Values are bounded strings so sink adapters never need to serialize
 * arbitrary application objects.</p>
 */
public final class AuditRecord {
    private final String eventId;
    private final Instant occurredAt;
    private final Map<String, String> fields;

    AuditRecord(AuditEvent event, Map<String, String> fields) {
        if (event == null) {
            throw new IllegalArgumentException("event must not be null");
        }
        if (fields == null) {
            throw new IllegalArgumentException("fields must not be null");
        }
        this.eventId = event.getEventId();
        this.occurredAt = event.getOccurredAt();
        LinkedHashMap<String, String> snapshot = new LinkedHashMap<String, String>();
        snapshot.put("@timestamp", occurredAt.toString());
        snapshot.putAll(fields);
        this.fields = Collections.unmodifiableMap(snapshot);
    }

    /**
     * @return stable identifier used for idempotent append
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * @return original UTC event occurrence time
     */
    public Instant getOccurredAt() {
        return occurredAt;
    }

    /**
     * @return immutable insertion-ordered normalized entry fields
     */
    public Map<String, String> asMap() {
        return fields;
    }
}
