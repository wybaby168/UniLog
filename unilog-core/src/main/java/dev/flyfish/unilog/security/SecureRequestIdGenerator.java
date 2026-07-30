/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import java.util.UUID;

/**
 * Generates random UUID-based request identifiers and validates externally supplied identifiers.
 *
 * <p>Generated values are 32 lowercase hexadecimal characters without separators. Supplied values
 * are accepted only when they satisfy {@link CorrelationIdentifiers#isRequestId(String)}.</p>
 */
public final class SecureRequestIdGenerator implements RequestIdGenerator {
    /**
     * Generates a new request identifier.
     *
     * @return a random 32-character hexadecimal identifier
     */
    @Override
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * Validates an identifier before it is trusted, echoed, or written to MDC.
     *
     * @param candidate candidate identifier
     * @return {@code true} when the identifier is safe to use
     */
    @Override
    public boolean isValid(String candidate) {
        return CorrelationIdentifiers.isRequestId(candidate);
    }
}
