/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

/**
 * Protects request processing from a faulty custom {@link RequestIdGenerator} implementation.
 *
 * <p>The decorator preserves a delegate's intentionally narrower validation policy while also
 * enforcing UniLog's baseline single-line request-identifier grammar. Delegate failures, blank
 * values, and unsafe generated values fall back to {@link SecureRequestIdGenerator}. This keeps
 * an observability extension from changing the outcome of an otherwise valid HTTP request.</p>
 */
public final class GuardedRequestIdGenerator implements RequestIdGenerator {
    private final RequestIdGenerator delegate;
    private final RequestIdGenerator fallback;

    /**
     * Creates a guarded strategy with the production UUID fallback.
     *
     * @param delegate application-provided request identifier strategy
     */
    public GuardedRequestIdGenerator(RequestIdGenerator delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate must not be null");
        }
        this.delegate = delegate;
        this.fallback = new SecureRequestIdGenerator();
    }

    /**
     * Generates a safe identifier through the delegate or the production fallback.
     *
     * @return a request identifier accepted by UniLog's baseline grammar
     * @throws IllegalStateException when the built-in fallback cannot produce a safe identifier
     */
    @Override
    public String generate() {
        String generated = generateSafely(delegate);
        if (generated != null) {
            return generated;
        }

        String fallbackValue = generateSafely(fallback);
        if (fallbackValue == null) {
            throw new IllegalStateException("Unable to generate a safe request identifier");
        }
        return fallbackValue;
    }

    /**
     * Validates a supplied identifier without allowing delegate failures to escape.
     *
     * @param candidate externally supplied request identifier
     * @return {@code true} only when both the baseline and delegate policies accept the value
     */
    @Override
    public boolean isValid(String candidate) {
        return CorrelationIdentifiers.isRequestId(candidate) && validatesSafely(delegate, candidate);
    }

    private String generateSafely(RequestIdGenerator generator) {
        try {
            String generated = generator.generate();
            return CorrelationIdentifiers.isRequestId(generated)
                && validatesSafely(generator, generated)
                ? generated
                : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private boolean validatesSafely(RequestIdGenerator generator, String candidate) {
        try {
            return generator.isValid(candidate);
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
