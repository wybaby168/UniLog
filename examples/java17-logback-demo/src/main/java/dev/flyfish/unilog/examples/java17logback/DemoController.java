/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.examples.java17logback;

import dev.flyfish.unilog.api.AuditEvent;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.context.MdcContextSnapshot;
import dev.flyfish.unilog.api.StructuredLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Demonstrates structured application, error, and audit logging from an HTTP endpoint.
 */
@RestController
@RequestMapping("/demo")
class DemoController {
    private final StructuredLogger log;
    private final AuditLogger auditLogger;

    DemoController(StructuredLoggerFactory loggerFactory, AuditLogger auditLogger) {
        this.log = loggerFactory.getLogger(DemoController.class);
        this.auditLogger = auditLogger;
    }

    @PostMapping("/orders/{orderId}")
    Map<String, Object> create(@PathVariable String orderId) {
        log.debug("order.validation.completed", LogFields.of("business.order.id", orderId));
        log.info("order.created", LogOutcome.SUCCESS,
            LogFields.of("business.order.id", orderId, "labels.channel", "demo"));
        return response("created", orderId);
    }

    @PostMapping("/orders/{orderId}/fail")
    Map<String, Object> fail(@PathVariable String orderId) {
        throw new OrderCreationException(orderId, "simulated dependency failure");
    }

    @PostMapping("/permissions/{userId}")
    Map<String, Object> grant(@PathVariable String userId) {
        auditLogger.log(AuditEvent.builder("permission.granted")
            .category("iam")
            .outcome(LogOutcome.SUCCESS)
            .actor("user", "demo-admin")
            .target("user", userId)
            .description("Grant demo-reader role to the selected user")
            .reason("DEMO-CHANGE-001")
            .changeSummary("grant demo-reader role")
            .fields(LogFields.of("labels.role", "demo-reader"))
            .build());
        return response("granted", userId);
    }

    @GetMapping("/async/{orderId}")
    Callable<Map<String, Object>> async(@PathVariable final String orderId) {
        Callable<Map<String, Object>> task = new Callable<Map<String, Object>>() {
            @Override
            public Map<String, Object> call() throws Exception {
                Thread.sleep(20L);
                log.info("order.async.completed", LogOutcome.SUCCESS,
                    LogFields.of("business.order.id", orderId));
                return response("completed", orderId);
            }
        };
        return MdcContextSnapshot.capture().wrap(task);
    }

    @ExceptionHandler(OrderCreationException.class)
    ResponseEntity<Map<String, Object>> handle(OrderCreationException exception) {
        log.error("order.creation.failed", "ORDER-1007",
            LogFields.of("business.order.id", exception.orderId), exception);
        return ResponseEntity.status(500).body(response("failed", exception.orderId));
    }

    private Map<String, Object> response(String status, String id) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("status", status);
        result.put("id", id);
        return result;
    }

    private static final class OrderCreationException extends RuntimeException {
        private final String orderId;
        private OrderCreationException(String orderId, String message) {
            super(message);
            this.orderId = orderId;
        }
    }
}
