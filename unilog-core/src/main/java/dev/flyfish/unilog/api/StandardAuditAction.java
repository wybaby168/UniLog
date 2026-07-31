/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Common audit actions with safe ECS category and type defaults.
 *
 * <p>Use an application-owned {@link LogEventName} enum for domain-specific actions. Passing one
 * of these constants to {@link AuditEvent#builder(StandardAuditAction)} also preselects the
 * associated {@link AuditCategory} and {@link AuditType}.</p>
 */
public enum StandardAuditAction implements LogEventName {
    AUTHENTICATION_FAILED(
        "authentication.failed",
        AuditCategory.AUTHENTICATION,
        AuditType.DENIED
    ),
    AUTHENTICATION_SUCCEEDED(
        "authentication.succeeded",
        AuditCategory.AUTHENTICATION,
        AuditType.START
    ),
    PERMISSION_GRANTED("permission.granted", AuditCategory.IAM, AuditType.CHANGE),
    PERMISSION_REVOKED("permission.revoked", AuditCategory.IAM, AuditType.CHANGE),
    ROLE_ASSIGNED("role.assigned", AuditCategory.IAM, AuditType.CHANGE),
    ROLE_REVOKED("role.revoked", AuditCategory.IAM, AuditType.CHANGE),
    IMPORTANT_DATA_CREATED("data.important.created", AuditCategory.DATABASE, AuditType.CREATION),
    IMPORTANT_DATA_UPDATED("data.important.updated", AuditCategory.DATABASE, AuditType.CHANGE),
    IMPORTANT_DATA_DELETED("data.important.deleted", AuditCategory.DATABASE, AuditType.DELETION),
    SENSITIVE_DATA_ACCESSED("data.sensitive.accessed", AuditCategory.DATABASE, AuditType.ACCESS),
    DATA_EXPORTED("data.exported", AuditCategory.FILE, AuditType.ACCESS),
    CONFIGURATION_CHANGED("configuration.changed", AuditCategory.CONFIGURATION, AuditType.CHANGE),
    SECURITY_POLICY_CHANGED(
        "security.policy.changed",
        AuditCategory.CONFIGURATION,
        AuditType.CHANGE
    ),
    ANOMALOUS_OPERATION_DENIED(
        "operation.anomalous.denied",
        AuditCategory.INTRUSION_DETECTION,
        AuditType.DENIED
    ),
    AUDIT_LOG_EXPORTED("audit.log.exported", AuditCategory.FILE, AuditType.ACCESS);

    private final String value;
    private final AuditCategory category;
    private final AuditType type;

    StandardAuditAction(String value, AuditCategory category, AuditType type) {
        this.value = value;
        this.category = category;
        this.type = type;
    }

    /** {@inheritDoc} */
    @Override
    public String value() {
        return value;
    }

    /**
     * @return default ECS audit category
     */
    public AuditCategory category() {
        return category;
    }

    /**
     * @return default ECS audit type
     */
    public AuditType type() {
        return type;
    }
}
