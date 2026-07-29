package com.company.platform.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RequestIdGeneratorTest {
    @Test
    void acceptsOnlyBoundedSingleLineIdentifiers() {
        SecureRequestIdGenerator generator = new SecureRequestIdGenerator();
        assertTrue(generator.isValid(generator.generate()));
        assertFalse(generator.isValid("short"));
        assertFalse(generator.isValid("valid-id\nforged"));
    }
}
