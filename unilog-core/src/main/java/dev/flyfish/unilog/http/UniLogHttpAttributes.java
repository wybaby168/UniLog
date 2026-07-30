/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

/**
 * Transport-neutral request attribute names shared by Spring Boot compatibility adapters.
 */
public final class UniLogHttpAttributes {
    /** Request attribute containing the validated UniLog request identifier. */
    public static final String REQUEST_ID = "unilog.request.id";

    private UniLogHttpAttributes() {
    }
}
