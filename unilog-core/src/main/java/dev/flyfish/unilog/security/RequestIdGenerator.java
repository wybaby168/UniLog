/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

/** Strategy for generating and validating externally visible request identifiers. */
public interface RequestIdGenerator {
    /**
     * Generates a new identifier for a request that did not supply an acceptable value.
     *
     * @return a nonblank identifier accepted by {@link #isValid(String)}
     */
    String generate();

    /**
     * Determines whether a supplied identifier is safe to echo and use for correlation.
     *
     * @param candidate candidate identifier
     * @return {@code true} when the identifier can be trusted as a correlation value
     */
    boolean isValid(String candidate);
}
