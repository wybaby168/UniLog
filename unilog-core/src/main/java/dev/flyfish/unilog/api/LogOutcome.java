/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/** Normalized ECS outcome associated with a completed operation. */
public enum LogOutcome {
    /** The operation completed successfully. */
    SUCCESS("success"),
    /** The operation completed unsuccessfully. */
    FAILURE("failure"),
    /** The operation outcome is not known or not applicable. */
    UNKNOWN("unknown");

    private final String ecsValue;

    LogOutcome(String ecsValue) {
        this.ecsValue = ecsValue;
    }

    /**
     * Returns the lowercase value defined by ECS for {@code event.outcome}.
     *
     * @return ECS outcome value
     */
    public String ecsValue() {
        return ecsValue;
    }
}
