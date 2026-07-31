/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Type-safe catalog entry for a stable application error code.
 *
 * <p>Business applications normally implement this interface with an enum maintained by the
 * owning domain. UniLog validates the returned value whenever an error event is published.</p>
 */
public interface LogErrorCode {
    /**
     * @return stable uppercase application error code
     */
    String value();
}
