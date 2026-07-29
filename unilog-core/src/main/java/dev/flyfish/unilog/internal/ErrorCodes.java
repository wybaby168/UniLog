/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.internal;

import java.util.regex.Pattern;

/** Validates stable uppercase application error codes used for alerting and aggregation. */
public final class ErrorCodes {
    private static final Pattern ERROR_CODE =
        Pattern.compile("[A-Z][A-Z0-9]*(?:[._-][A-Z0-9]+)*");

    private ErrorCodes() {
    }

    /**
     * Validates and returns an application error code.
     *
     * @param value candidate error code
     * @return validated code
     * @throws IllegalArgumentException when the value is blank, too long, or unstable
     */
    public static String requireValid(String value) {
        if (value == null || value.length() > 64 || !ERROR_CODE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Error code must be uppercase and use letters, digits, '.', '_' or '-': " + value
            );
        }
        return value;
    }
}
