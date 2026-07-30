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

/** Verifies fail-safe request identifier generation and baseline validation enforcement. */
class GuardedRequestIdGeneratorTest {
    @Test
    void fallsBackWhenCustomGenerationFails() {
        GuardedRequestIdGenerator generator = new GuardedRequestIdGenerator(
            new ThrowingRequestIdGenerator()
        );

        assertTrue(CorrelationIdentifiers.isRequestId(generator.generate()));
    }

    @Test
    void rejectsUnsafeValuesEvenWhenDelegateAcceptsEverything() {
        GuardedRequestIdGenerator generator = new GuardedRequestIdGenerator(
            new PermissiveRequestIdGenerator()
        );

        assertFalse(generator.isValid("forged\nrequest"));
        assertTrue(generator.isValid("gateway-request-1234"));
    }

    private static final class ThrowingRequestIdGenerator implements RequestIdGenerator {
        @Override
        public String generate() {
            throw new IllegalStateException("broken custom generator");
        }

        @Override
        public boolean isValid(String candidate) {
            throw new IllegalStateException("broken custom validator");
        }
    }

    private static final class PermissiveRequestIdGenerator implements RequestIdGenerator {
        @Override
        public String generate() {
            return "gateway-request-1234";
        }

        @Override
        public boolean isValid(String candidate) {
            return true;
        }
    }
}
