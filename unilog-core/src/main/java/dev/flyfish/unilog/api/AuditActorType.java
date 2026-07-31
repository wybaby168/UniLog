/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Common stable actor types used by audit and identity contexts.
 */
public enum AuditActorType {
    USER("user"),
    ADMIN("admin"),
    SERVICE("service"),
    SYSTEM("system"),
    ANONYMOUS("anonymous");

    private final String value;

    AuditActorType(String value) {
        this.value = value;
    }

    /**
     * @return normalized actor type
     */
    public String value() {
        return value;
    }
}
