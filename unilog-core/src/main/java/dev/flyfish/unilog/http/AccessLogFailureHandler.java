/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

import dev.flyfish.unilog.api.AccessLogEvent;

/**
 * Handles access-log assembly or publication failures after request processing has completed.
 *
 * <p>This is a fail-open diagnostic port. Implementations must never throw, block indefinitely, or
 * mutate the completed HTTP response. The event may be {@code null} when failure occurred before a
 * valid access event could be assembled.</p>
 */
public interface AccessLogFailureHandler {
    /**
     * Receives an access-log failure without affecting the completed business request.
     *
     * @param event event that could not be published, or {@code null} when assembly failed
     * @param failure assembly or backend failure; never {@code null}
     */
    void handle(AccessLogEvent event, RuntimeException failure);
}
