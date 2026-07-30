/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.config.LoggingSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Type-safe Spring Boot configuration binding for the UniLog property namespace.
 */
@ConfigurationProperties(prefix = "flyfish.unilog")
public class UniLogProperties extends LoggingSettings {
}
