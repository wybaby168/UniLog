/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.starter;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
/**
 * Verifies that every packaged Logback configuration can be parsed and exposes a root appender.
 */

class LogbackConfigurationTest {
    @Test
    void allConfigurationsLoad() throws Exception {
        System.setProperty("ULOG_LOG_BASE", "target/test-logs/logback");
        for (String mode : new String[]{"local", "console", "file", "both"}) {
            URL resource = getClass().getClassLoader().getResource("unilog/logback/" + mode + ".xml");
            assertNotNull(resource, mode);
            LoggerContext context = new LoggerContext();
            context.setName("test-" + mode);
            JoranConfigurator configurator = new JoranConfigurator();
            configurator.setContext(context);
            configurator.doConfigure(resource);
            assertTrue(context.getLogger(Logger.ROOT_LOGGER_NAME).iteratorForAppenders().hasNext(), mode);
            context.stop();
        }
    }
}
