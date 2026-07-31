/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Reusable governed field names shared by many applications.
 *
 * <p>Domain-specific fields such as {@code business.order.id} belong in an application-owned enum
 * implementing {@link LogFieldName}; this catalog intentionally contains only cross-domain keys.</p>
 */
public enum CommonLogField implements LogFieldName {
    BUSINESS_TENANT_ID("business.tenant.id"),
    BUSINESS_OPERATION_ID("business.operation.id"),
    BUSINESS_RESOURCE_ID("business.resource.id"),
    APPLICATION_COMPONENT("application.component"),
    APPLICATION_MODULE("application.module"),
    LABELS_CHANNEL("labels.channel"),
    LABELS_ROLE("labels.role");

    private final String value;

    CommonLogField(String value) {
        this.value = value;
    }

    /** {@inheritDoc} */
    @Override
    public String value() {
        return value;
    }
}
