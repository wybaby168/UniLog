/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Type-safe catalog entry for a stable structured-log event name.
 *
 * <p>Business applications normally implement this interface with an enum so each event string is
 * declared once and reused by every caller. UniLog validates {@link #value()} at publication time,
 * therefore a custom implementation cannot bypass the lowercase dot-notation contract.</p>
 */
public interface LogEventName {
    /**
     * @return stable lowercase dot-separated event name
     */
    String value();
}
