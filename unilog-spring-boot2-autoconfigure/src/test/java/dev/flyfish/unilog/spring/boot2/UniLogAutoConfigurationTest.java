/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot2;

import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
/** Verifies that core UniLog beans and configuration properties are registered by auto-configuration. */

class UniLogAutoConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(UniLogAutoConfiguration.class));

    @Test
    void registersCoreApisAndBindsSecurityLimits() {
        runner.withPropertyValues("flyfish.unilog.security.max-value-length=1024")
            .run(context -> {
                assertThat(context).hasSingleBean(StructuredLoggerFactory.class);
                assertThat(context).hasSingleBean(AuditLogger.class);
                assertThat(context.getBean(UniLogProperties.class)
                    .getSecurity().getMaxValueLength()).isEqualTo(1024);
            });
    }
}
