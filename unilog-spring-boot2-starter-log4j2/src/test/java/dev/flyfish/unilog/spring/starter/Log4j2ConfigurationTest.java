/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.starter;

import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
/**
 * Verifies that every packaged Log4j2 configuration can be parsed and exposes appenders.
 */

class Log4j2ConfigurationTest {
    @Test
    void allConfigurationsLoad() throws Exception {
        System.setProperty("ULOG_LOG_BASE", "target/test-logs/log4j2");
        for (String mode : new String[]{"local", "console", "file", "both"}) {
            URL resource = getClass().getClassLoader().getResource("unilog/log4j2/" + mode + ".xml");
            assertNotNull(resource, mode);
            LoggerContext context = Configurator.initialize("test-" + mode, null, resource.toURI());
            assertNotNull(context);
            assertFalse(context.getConfiguration().getAppenders().isEmpty(), mode);
            context.stop();
        }
    }
}
