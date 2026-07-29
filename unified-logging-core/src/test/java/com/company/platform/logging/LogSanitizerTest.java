package com.company.platform.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogSanitizerTest {
    @Test
    void removesControlCharactersAndBoundsValues() {
        LogSanitizer sanitizer = new LogSanitizer(128, 10);
        String result = sanitizer.sanitizeText("a\r\nb\tc");
        assertEquals("a  b c", result);
        assertFalse(result.contains("\n"));
    }

    @Test
    void masksSensitiveKeysWithoutInspectingTheValue() {
        LogSanitizer sanitizer = new LogSanitizer();
        assertEquals(LogSanitizer.REDACTED, sanitizer.sanitizeValue("http.request.header.authorization", "Bearer abc"));
        assertEquals(LogSanitizer.REDACTED, sanitizer.sanitizeValue("custom.password", "secret"));
    }

    @Test
    void neverCallsUnknownObjectToString() {
        Object dangerous = new Object() {
            @Override public String toString() { throw new AssertionError("must not be called"); }
        };
        assertTrue(new LogSanitizer().sanitizeValue("custom.value", dangerous).startsWith("[object:"));
    }
}
