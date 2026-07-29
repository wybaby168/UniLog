/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Port used by transport adapters to publish one completed access-log event.
 *
 * <p>The interface keeps Servlet-specific code independent from the concrete SLF4J implementation
 * and allows applications to replace the publisher without replacing the HTTP filters.</p>
 */
public interface AccessLogPublisher {
    /**
     * Publishes one completed request event.
     *
     * @param event immutable request completion data
     * @throws RuntimeException when the configured logging backend rejects the event
     */
    void publish(AccessLogEvent event);
}
