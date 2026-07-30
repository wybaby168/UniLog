/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.internal;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** ECS event.category and event.type values used by the audit API. */
public final class EcsEventTaxonomy {
    private static final Set<String> CATEGORIES = immutable(
        "authentication", "configuration", "database", "driver", "email", "file", "host", "iam",
        "intrusion_detection", "malware", "network", "package", "process", "registry", "session",
        "threat", "vulnerability", "web"
    );
    private static final Set<String> TYPES = immutable(
        "access", "admin", "allowed", "change", "connection", "creation", "deletion", "denied",
        "end", "error", "group", "indicator", "info", "installation", "protocol", "start", "user"
    );

    private EcsEventTaxonomy() {
    }

    public static String requireCategory(String value) {
        return require("event.category", value, CATEGORIES);
    }

    public static String requireType(String value) {
        return require("event.type", value, TYPES);
    }

    private static String require(String field, String value, Set<String> allowed) {
        if (value == null || !allowed.contains(value)) {
            throw new IllegalArgumentException(field + " must use the ECS taxonomy: " + value);
        }
        return value;
    }

    private static Set<String> immutable(String... values) {
        return Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(values)));
    }
}
