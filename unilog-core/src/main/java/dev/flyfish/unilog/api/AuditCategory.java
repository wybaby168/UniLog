/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Supported ECS {@code event.category} values for audit events.
 */
public enum AuditCategory {
    AUTHENTICATION("authentication"),
    CONFIGURATION("configuration"),
    DATABASE("database"),
    DRIVER("driver"),
    EMAIL("email"),
    FILE("file"),
    HOST("host"),
    IAM("iam"),
    INTRUSION_DETECTION("intrusion_detection"),
    MALWARE("malware"),
    NETWORK("network"),
    PACKAGE("package"),
    PROCESS("process"),
    REGISTRY("registry"),
    SESSION("session"),
    THREAT("threat"),
    VULNERABILITY("vulnerability"),
    WEB("web");

    private final String ecsValue;

    AuditCategory(String ecsValue) {
        this.ecsValue = ecsValue;
    }

    /**
     * @return ECS field value
     */
    public String ecsValue() {
        return ecsValue;
    }
}
