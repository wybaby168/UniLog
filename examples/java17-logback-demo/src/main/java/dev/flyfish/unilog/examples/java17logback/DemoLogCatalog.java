/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.examples.java17logback;

import dev.flyfish.unilog.api.LogErrorCode;
import dev.flyfish.unilog.api.LogEventName;
import dev.flyfish.unilog.api.LogFieldName;

/**
 * Application-owned catalog that keeps business log identifiers out of call sites.
 */
final class DemoLogCatalog {
    private DemoLogCatalog() {
    }

    enum Event implements LogEventName {
        ORDER_VALIDATION_COMPLETED("order.validation.completed"),
        ORDER_CREATED("order.created"),
        ORDER_ASYNC_COMPLETED("order.async.completed"),
        ORDER_CREATION_FAILED("order.creation.failed");

        private final String value;

        Event(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    enum Field implements LogFieldName {
        ORDER_ID("business.order.id");

        private final String value;

        Field(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }

    enum Error implements LogErrorCode {
        ORDER_CREATION_FAILED("ORDER-1007");

        private final String value;

        Error(String value) {
            this.value = value;
        }

        @Override
        public String value() {
            return value;
        }
    }
}
