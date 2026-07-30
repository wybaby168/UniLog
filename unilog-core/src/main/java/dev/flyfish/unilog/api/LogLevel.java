/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/** Backend-neutral severity understood by the structured logging API. */
public enum LogLevel {
    /** Very detailed diagnostic events disabled in ordinary environments. */
    TRACE,
    /** Developer diagnostics disabled in production by default. */
    DEBUG,
    /** Normal business and lifecycle completion events. */
    INFO,
    /** Recoverable degradation or intervention-worthy conditions. */
    WARN,
    /** Failed operations requiring investigation or alerting. */
    ERROR
}
