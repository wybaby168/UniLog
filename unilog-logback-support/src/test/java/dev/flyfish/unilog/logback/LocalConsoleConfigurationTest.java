/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.logback;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import dev.flyfish.unilog.api.AccessLogEvent;
import dev.flyfish.unilog.api.AccessLogger;
import dev.flyfish.unilog.api.AuditActorType;
import dev.flyfish.unilog.api.AuditContext;
import dev.flyfish.unilog.api.AuditEvent;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.api.StandardAuditAction;
import dev.flyfish.unilog.api.StructuredLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import dev.flyfish.unilog.context.MdcScope;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URL;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies the real Logback LOCAL configuration through the public UniLog APIs. */
class LocalConsoleConfigurationTest {
    private static final String REQUEST_ID = "request-12345678";

    @Test
    void rendersCompactAppHttpAndAuditLines() throws Exception {
        PrintStream originalOut = System.out;
        String originalServiceName = System.getProperty("ULOG_SERVICE_NAME");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        try {
            System.setOut(new PrintStream(output, true, "UTF-8"));
            System.setProperty("ULOG_SERVICE_NAME", "oac-data");
            context.reset();
            JoranConfigurator configurator = new JoranConfigurator();
            configurator.setContext(context);
            URL configuration = requireResource("unilog/logback/local.xml");
            configurator.doConfigure(configuration);

            emitRepresentativeEvents();
            context.stop();

            String text = output.toString("UTF-8");
            assertTrue(text.matches("(?s).*INFO  oac-data APP .*order.loaded success req="
                + REQUEST_ID + ".*"));
            assertTrue(text.contains("INFO  oac-data HTTP GET /data/users -> 200 47ms success"
                + " user=U-100 req=" + REQUEST_ID));
            assertTrue(text.contains("AUDIT oac-data authentication.succeeded success user=U-100"
                + " req=" + REQUEST_ID + " - User authentication succeeded"));
        } finally {
            context.stop();
            restoreProperty("ULOG_SERVICE_NAME", originalServiceName);
            System.setOut(originalOut);
        }
    }

    private void emitRepresentativeEvents() {
        StructuredLogger application = new StructuredLoggerFactory()
            .getLogger(LocalConsoleConfigurationTest.class);
        try (MdcScope ignored = MdcScope.open(
            Collections.singletonMap("request.id", REQUEST_ID))) {
            application.info("order.loaded", LogOutcome.SUCCESS, LogFields.empty());
        }

        AuditContext identity = AuditContext.builder(AuditActorType.USER, "U-100").build();
        new AccessLogger().publish(AccessLogEvent.builder()
            .method("GET")
            .path("/data/users")
            .status(200)
            .durationNanos(47_800_000L)
            .requestId(REQUEST_ID)
            .auditContext(identity)
            .build());

        try (MdcScope ignored = MdcScope.open(
            Collections.singletonMap("request.id", REQUEST_ID))) {
            new AuditLogger().log(AuditEvent.builder(StandardAuditAction.AUTHENTICATION_SUCCEEDED)
                .outcome(LogOutcome.SUCCESS)
                .actor(AuditActorType.USER, "U-100")
                .description("User authentication succeeded")
                .build());
        }
    }

    private URL requireResource(String path) {
        URL resource = LocalConsoleConfigurationTest.class.getClassLoader().getResource(path);
        if (resource == null) {
            throw new IllegalStateException("Missing test resource: " + path);
        }
        return resource;
    }

    private void restoreProperty(String key, String value) {
        if (value == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, value);
        }
    }
}
