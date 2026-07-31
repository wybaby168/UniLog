/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import lombok.CustomLog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Proves Lombok generates a usable UniLog {@code log} field from repository configuration. */
@CustomLog
class LombokCustomLogCompatibilityTest {
    @Test
    void generatedFieldUsesStructuredLogger() {
        assertNotNull(log);
        log.info("lombok.customlog.compatibility");
    }
}
