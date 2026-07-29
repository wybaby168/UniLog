/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.examples.boot4logback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Executable Spring Boot 4 compatibility demonstration using Logback.
 */
@SpringBootApplication
public class Boot4LogbackDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(Boot4LogbackDemoApplication.class, args);
    }
}
