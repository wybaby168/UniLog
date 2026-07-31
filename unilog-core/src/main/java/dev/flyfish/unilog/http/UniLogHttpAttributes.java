/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

import dev.flyfish.unilog.api.AuditContext;

/**
 * Transport-neutral request attribute names shared by Spring Boot compatibility adapters.
 */
public final class UniLogHttpAttributes {
    /** Request attribute containing the validated UniLog request identifier. */
    public static final String REQUEST_ID = "unilog.request.id";
    /**
     * Request attribute containing an immutable {@link AuditContext} installed after
     * authentication.
     */
    public static final String AUDIT_CONTEXT = "unilog.audit.context";
    /** Marker showing that the configured identity provider has already run for this request. */
    public static final String IDENTITY_RESOLVED = "unilog.identity.resolved";

    private UniLogHttpAttributes() {
    }
}
