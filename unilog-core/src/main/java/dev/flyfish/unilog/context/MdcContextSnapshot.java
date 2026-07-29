/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.context;

import org.slf4j.MDC;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Immutable MDC snapshot for executors, schedulers, callbacks, and message-consumer handoffs.
 * Always restores the worker thread's previous context after the delegated task completes.
 */
public final class MdcContextSnapshot {
    private final Map<String, String> context;

    private MdcContextSnapshot(Map<String, String> context) {
        this.context = context == null || context.isEmpty()
            ? Collections.<String, String>emptyMap()
            : Collections.unmodifiableMap(new HashMap<String, String>(context));
    }

    public static MdcContextSnapshot capture() {
        return new MdcContextSnapshot(MDC.getCopyOfContextMap());
    }

    public static MdcContextSnapshot empty() {
        return new MdcContextSnapshot(Collections.<String, String>emptyMap());
    }

    public Runnable wrap(final Runnable delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate must not be null");
        }
        return new Runnable() {
            @Override
            public void run() {
                Map<String, String> previous = MDC.getCopyOfContextMap();
                install();
                try {
                    delegate.run();
                } finally {
                    restore(previous);
                }
            }
        };
    }

    public <T> Callable<T> wrap(final Callable<T> delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate must not be null");
        }
        return new Callable<T>() {
            @Override
            public T call() throws Exception {
                Map<String, String> previous = MDC.getCopyOfContextMap();
                install();
                try {
                    return delegate.call();
                } finally {
                    restore(previous);
                }
            }
        };
    }

    public Map<String, String> asMap() {
        return context;
    }

    private void install() {
        if (context.isEmpty()) {
            MDC.clear();
        } else {
            MDC.setContextMap(context);
        }
    }

    private static void restore(Map<String, String> previous) {
        if (previous == null || previous.isEmpty()) {
            MDC.clear();
        } else {
            MDC.setContextMap(previous);
        }
    }
}
