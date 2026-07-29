/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

import dev.flyfish.unilog.api.AccessLogEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fail-open access-log failure handler that emits at most one diagnostic per configured interval.
 */
public final class RateLimitedAccessLogFailureHandler implements AccessLogFailureHandler {
    public static final long DEFAULT_REPORT_INTERVAL_SECONDS = 60L;

    private final Logger logger;
    private final long reportIntervalNanos;
    private final AtomicLong nextReportNanos = new AtomicLong(Long.MIN_VALUE);

    /** Creates a handler that reports at most once per minute. */
    public RateLimitedAccessLogFailureHandler() {
        this(DEFAULT_REPORT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Creates a handler with an explicit reporting interval.
     *
     * @param interval positive interval value
     * @param unit interval unit
     */
    public RateLimitedAccessLogFailureHandler(long interval, TimeUnit unit) {
        if (interval < 1L) {
            throw new IllegalArgumentException("interval must be positive");
        }
        if (unit == null) {
            throw new IllegalArgumentException("unit must not be null");
        }
        this.logger = LoggerFactory.getLogger(RateLimitedAccessLogFailureHandler.class);
        this.reportIntervalNanos = unit.toNanos(interval);
    }

    @Override
    public void handle(AccessLogEvent event, RuntimeException failure) {
        if (failure == null || !acquireReportSlot(System.nanoTime())) {
            return;
        }
        try {
            logger.warn("unilog.access.publish.failed", failure);
        } catch (RuntimeException ignored) {
            // A diagnostic path must never replace the already completed business response.
        }
    }

    private boolean acquireReportSlot(long now) {
        while (true) {
            long current = nextReportNanos.get();
            if (current != Long.MIN_VALUE && now - current < 0L) {
                return false;
            }
            long next = now + reportIntervalNanos;
            if (next < now) {
                next = Long.MAX_VALUE;
            }
            if (nextReportNanos.compareAndSet(current, next)) {
                return true;
            }
        }
    }
}
