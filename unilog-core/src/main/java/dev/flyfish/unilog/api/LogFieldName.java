/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Type-safe catalog entry for one governed application field key.
 *
 * <p>Applications normally implement this interface with a domain enum. Keys are still validated
 * against the {@code business.*}, {@code application.*}, and {@code labels.*} namespaces when
 * added to {@link LogFields}.</p>
 */
public interface LogFieldName {
    /**
     * @return governed structured-field key
     */
    String value();
}
