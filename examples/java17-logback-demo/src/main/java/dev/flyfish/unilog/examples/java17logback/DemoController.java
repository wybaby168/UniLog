/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.examples.java17logback;

import dev.flyfish.unilog.api.AuditEvent;
import dev.flyfish.unilog.api.AuditActorType;
import dev.flyfish.unilog.api.AuditLogger;
import dev.flyfish.unilog.api.CommonLogField;
import dev.flyfish.unilog.api.LogFields;
import dev.flyfish.unilog.api.LogOutcome;
import dev.flyfish.unilog.api.StandardAuditAction;
import dev.flyfish.unilog.api.StructuredLogger;
import dev.flyfish.unilog.api.StructuredLoggerFactory;
import dev.flyfish.unilog.context.MdcContextSnapshot;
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
        log.debug(DemoLogCatalog.Event.ORDER_VALIDATION_COMPLETED,
            LogFields.of(DemoLogCatalog.Field.ORDER_ID, orderId));
        log.info(DemoLogCatalog.Event.ORDER_CREATED, LogOutcome.SUCCESS,
            LogFields.of(
                DemoLogCatalog.Field.ORDER_ID, orderId,
                CommonLogField.LABELS_CHANNEL, "demo"
            ));
        return response("created", orderId);
    }

    @PostMapping("/orders/{orderId}/fail")
    Map<String, Object> fail(@PathVariable String orderId) {
        throw new OrderCreationException(orderId, "simulated dependency failure");
    }

    @PostMapping("/permissions/{userId}")
    Map<String, Object> grant(@PathVariable String userId) {
        auditLogger.log(AuditEvent.builder(StandardAuditAction.PERMISSION_GRANTED)
            .outcome(LogOutcome.SUCCESS)
            .actor(AuditActorType.ADMIN, "demo-admin")
            .target("user", userId)
            .description("Grant demo-reader role to the selected user")
            .reason("DEMO-CHANGE-001")
            .changeSummary("grant demo-reader role")
            .fields(LogFields.of(CommonLogField.LABELS_ROLE, "demo-reader"))
            .build());
        return response("granted", userId);
    }

    @GetMapping("/async/{orderId}")
    Callable<Map<String, Object>> async(@PathVariable final String orderId) {
        Callable<Map<String, Object>> task = new Callable<Map<String, Object>>() {
            @Override
            public Map<String, Object> call() throws Exception {
                Thread.sleep(20L);
                log.info(DemoLogCatalog.Event.ORDER_ASYNC_COMPLETED, LogOutcome.SUCCESS,
                    LogFields.of(DemoLogCatalog.Field.ORDER_ID, orderId));
                return response("completed", orderId);
            }
        };
        return MdcContextSnapshot.capture().wrap(task);
    }

    @ExceptionHandler(OrderCreationException.class)
    ResponseEntity<Map<String, Object>> handle(OrderCreationException exception) {
        log.error(
            DemoLogCatalog.Event.ORDER_CREATION_FAILED,
            DemoLogCatalog.Error.ORDER_CREATION_FAILED,
            LogFields.of(DemoLogCatalog.Field.ORDER_ID, exception.orderId),
            exception
        );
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
