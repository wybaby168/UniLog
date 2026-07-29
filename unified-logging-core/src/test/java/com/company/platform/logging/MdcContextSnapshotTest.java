package com.company.platform.logging;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
