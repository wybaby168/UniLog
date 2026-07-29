/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.internal;

import java.util.regex.Pattern;
/**
 * Validates stable lowercase dot-separated event names.
 */

public final class EventNames {
    private static final Pattern EVENT_NAME = Pattern.compile("[a-z0-9]+(?:\\.[a-z0-9]+)*");

    private EventNames() {
    }

    public static String requireValid(String value) {
        if (value == null || !EVENT_NAME.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Event name must use lowercase dot notation, for example order.created: " + value
            );
        }
        return value;
    }
}
