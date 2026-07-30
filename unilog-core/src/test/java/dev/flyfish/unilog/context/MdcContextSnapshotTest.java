/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
/**
 * Verifies diagnostic-context capture, installation, and restoration across task boundaries.
 */

class MdcContextSnapshotTest {
    @AfterEach
    void clear() {
        MDC.clear();
    }

    @Test
    void wrapsRunnableAndRestoresWorkerContext() {
        MDC.put("request.id", "captured");
        Runnable task = MdcContextSnapshot.capture().wrap(new Runnable() {
            @Override
            public void run() {
                assertEquals("captured", MDC.get("request.id"));
                MDC.put("temporary", "inside");
            }
        });

        MDC.put("request.id", "worker");
        task.run();

        assertEquals("worker", MDC.get("request.id"));
        assertNull(MDC.get("temporary"));
    }

    @Test
    void wrapsCallable() throws Exception {
        MDC.put("trace.id", "trace-1");
        Callable<String> task = MdcContextSnapshot.capture().wrap(new Callable<String>() {
            @Override
            public String call() {
                return MDC.get("trace.id");
            }
        });
        MDC.clear();
        assertEquals("trace-1", task.call());
        assertNull(MDC.get("trace.id"));
    }
}
