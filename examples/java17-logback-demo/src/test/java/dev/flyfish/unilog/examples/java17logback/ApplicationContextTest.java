/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.examples.java17logback;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"flyfish.unilog.mode=local", "flyfish.unilog.access.enabled=false"})
/**
 * Verifies that the demonstration application starts with the selected UniLog compatibility line.
 */
class ApplicationContextTest {
    @Test
    void contextLoads() {
    }
}
