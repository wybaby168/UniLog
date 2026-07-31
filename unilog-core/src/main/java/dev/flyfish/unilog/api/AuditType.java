/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Supported ECS {@code event.type} values for audit events.
 */
public enum AuditType {
    ACCESS("access"),
    ADMIN("admin"),
    ALLOWED("allowed"),
    CHANGE("change"),
    CONNECTION("connection"),
    CREATION("creation"),
    DELETION("deletion"),
    DENIED("denied"),
    END("end"),
    ERROR("error"),
    GROUP("group"),
    INDICATOR("indicator"),
    INFO("info"),
    INSTALLATION("installation"),
    PROTOCOL("protocol"),
    START("start"),
    USER("user");

    private final String ecsValue;

    AuditType(String ecsValue) {
        this.ecsValue = ecsValue;
    }

    /**
     * @return ECS field value
     */
    public String ecsValue() {
        return ecsValue;
    }
}
