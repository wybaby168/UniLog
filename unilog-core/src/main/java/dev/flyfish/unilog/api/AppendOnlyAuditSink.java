/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Port for durably appending normalized audit records to independently controlled storage.
 *
 * <p>Implementations should be append-only, idempotent by {@link AuditRecord#getEventId()}, and
 * return only after the entry is durably accepted by a WORM, object-lock, ledger, or equivalent
 * immutable system. Implementations must throw on failure so the audited business operation can
 * fail closed or enter an explicit recovery workflow.</p>
 */
public interface AppendOnlyAuditSink {
    /**
     * Durably appends one normalized audit record.
     *
     * @param entry immutable sanitized audit entry
     * @throws RuntimeException when durable append cannot be confirmed
     */
    void append(AuditRecord entry);
}
