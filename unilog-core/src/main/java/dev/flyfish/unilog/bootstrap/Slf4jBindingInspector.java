/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.bootstrap;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;

/**
 * Inspects SLF4J 1.x bindings and SLF4J 2.x providers without initializing a logging backend.
 */
final class Slf4jBindingInspector {
    private static final String PROVIDER_DESCRIPTOR =
        "META-INF/services/org.slf4j.spi.SLF4JServiceProvider";
    private static final String STATIC_BINDER = "org/slf4j/impl/StaticLoggerBinder.class";

    private Slf4jBindingInspector() {
    }

    static Summary inspect(ClassLoader classLoader) {
        try {
            Set<String> providerResources = resourceLocations(classLoader, PROVIDER_DESCRIPTOR);
            Set<String> providers = providerImplementations(classLoader, PROVIDER_DESCRIPTOR);
            Set<String> binders = resourceLocations(classLoader, STATIC_BINDER);
            return new Summary(providerResources.size(), providers.size(), binders.size());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to inspect SLF4J providers", ex);
        }
    }

    private static Set<String> resourceLocations(ClassLoader classLoader, String name)
        throws IOException {
        Set<String> locations = new HashSet<String>();
        Enumeration<URL> resources = classLoader.getResources(name);
        while (resources.hasMoreElements()) {
            locations.add(resources.nextElement().toExternalForm());
        }
        return locations;
    }

    private static Set<String> providerImplementations(ClassLoader classLoader, String name)
        throws IOException {
        Set<String> implementations = new HashSet<String>();
        Enumeration<URL> resources = classLoader.getResources(name);
        while (resources.hasMoreElements()) {
            URL resource = resources.nextElement();
            InputStream stream = resource.openStream();
            try {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)
                );
                String line;
                while ((line = reader.readLine()) != null) {
                    int comment = line.indexOf('#');
                    String value = comment >= 0 ? line.substring(0, comment) : line;
                    value = value.trim();
                    if (!value.isEmpty()) {
                        implementations.add(value);
                    }
                }
            } finally {
                stream.close();
            }
        }
        return implementations;
    }

    /** Immutable provider count summary. */
    static final class Summary {
        private final int providerResourceCount;
        private final int providerImplementationCount;
        private final int staticBinderCount;

        private Summary(int providerResourceCount,
                        int providerImplementationCount,
                        int staticBinderCount) {
            this.providerResourceCount = providerResourceCount;
            this.providerImplementationCount = providerImplementationCount;
            this.staticBinderCount = staticBinderCount;
        }

        int getProviderResourceCount() {
            return providerResourceCount;
        }

        int getProviderImplementationCount() {
            return providerImplementationCount;
        }

        int getStaticBinderCount() {
            return staticBinderCount;
        }
    }
}
