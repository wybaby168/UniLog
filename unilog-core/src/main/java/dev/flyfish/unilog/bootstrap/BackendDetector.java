/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.bootstrap;

import dev.flyfish.unilog.config.LoggingBackend;

import java.net.URL;

/**
 * Detects the concrete SLF4J backend and rejects ambiguous runtime class paths.
 *
 * <p>Resource lookup is used instead of loading backend implementation classes. This keeps the core
 * module backend-neutral, avoids class initialization during early bootstrap, and produces clear
 * startup failures for dual backends, multiple SLF4J providers, or missing bindings.</p>
 */
public final class BackendDetector {
    private static final String LOGBACK_CONTEXT_RESOURCE =
        "ch/qos/logback/classic/LoggerContext.class";
    private static final String LOG4J2_CONTEXT_RESOURCE =
        "org/apache/logging/log4j/core/LoggerContext.class";

    private BackendDetector() {
    }

    /**
     * Resolves and validates the effective logging backend.
     *
     * @param configured explicitly configured backend, or {@code null} for automatic detection
     * @param classLoader class loader used to inspect the application runtime
     * @return the single effective backend
     * @throws IllegalStateException when the runtime contains no backend, multiple backends,
     *                               multiple SLF4J providers, or a configured backend conflict
     */
    public static LoggingBackend detect(LoggingBackend configured, ClassLoader classLoader) {
        LoggingBackend requested = configured == null ? LoggingBackend.AUTO : configured;
        ClassLoader loader = classLoader == null
            ? BackendDetector.class.getClassLoader()
            : classLoader;

        boolean logback = resourcePresent(LOGBACK_CONTEXT_RESOURCE, loader);
        boolean log4j2 = resourcePresent(LOG4J2_CONTEXT_RESOURCE, loader);
        LoggingBackend detected = resolveBackend(requested, logback, log4j2);
        validateSlf4jBinding(loader);
        return detected;
    }

    private static LoggingBackend resolveBackend(LoggingBackend requested,
                                                 boolean logback,
                                                 boolean log4j2) {
        if (requested == LoggingBackend.AUTO) {
            if (logback == log4j2) {
                throw new IllegalStateException(logback
                    ? "Both Logback and Log4j2 are present. Exclude one backend before startup."
                    : "No supported logging backend is present. Add one UniLog starter.");
            }
            return logback ? LoggingBackend.LOGBACK : LoggingBackend.LOG4J2;
        }
        if (requested == LoggingBackend.LOGBACK && !logback) {
            throw new IllegalStateException(
                "flyfish.unilog.backend=logback but logback-classic is absent"
            );
        }
        if (requested == LoggingBackend.LOG4J2 && !log4j2) {
            throw new IllegalStateException(
                "flyfish.unilog.backend=log4j2 but log4j-core is absent"
            );
        }
        if (requested == LoggingBackend.LOGBACK && log4j2) {
            throw new IllegalStateException("Log4j2 is also present; only one backend is allowed");
        }
        if (requested == LoggingBackend.LOG4J2 && logback) {
            throw new IllegalStateException(
                "Logback is also present; exclude spring-boot-starter-logging"
            );
        }
        return requested;
    }

    private static void validateSlf4jBinding(ClassLoader classLoader) {
        Slf4jBindingInspector.Summary summary = Slf4jBindingInspector.inspect(classLoader);
        if (summary.getProviderResourceCount() > 1
            || summary.getProviderImplementationCount() > 1) {
            throw new IllegalStateException(
                "Multiple SLF4J 2.x providers are present. Keep exactly one logging backend."
            );
        }
        if (summary.getStaticBinderCount() > 1) {
            throw new IllegalStateException(
                "Multiple SLF4J 1.x bindings are present. Keep exactly one logging backend."
            );
        }
        boolean providerPresent = summary.getProviderImplementationCount() == 1;
        boolean binderPresent = summary.getStaticBinderCount() == 1;
        if (providerPresent && binderPresent) {
            throw new IllegalStateException(
                "SLF4J 1.x binding and SLF4J 2.x provider are both present; align the API and backend generation."
            );
        }
        if (!providerPresent && !binderPresent) {
            throw new IllegalStateException(
                "No SLF4J binding or provider is present. Add the matching UniLog starter."
            );
        }
    }

    private static boolean resourcePresent(String resourceName, ClassLoader classLoader) {
        URL resource = classLoader.getResource(resourceName);
        return resource != null;
    }
}
