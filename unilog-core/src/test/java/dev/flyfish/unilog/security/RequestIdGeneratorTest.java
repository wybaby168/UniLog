/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies generation and strict validation of request identifiers.
 */

class RequestIdGeneratorTest {
    @Test
    void acceptsOnlyBoundedSingleLineIdentifiers() {
        SecureRequestIdGenerator generator = new SecureRequestIdGenerator();
        assertTrue(generator.isValid(generator.generate()));
        assertFalse(generator.isValid("short"));
        assertFalse(generator.isValid("valid-id\nforged"));
    }
}
