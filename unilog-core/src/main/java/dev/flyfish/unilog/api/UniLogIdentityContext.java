/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Minimal transport projection supplied to a {@link UniLogIdentityProvider}.
 *
 * <p>The context intentionally excludes cookies, authorization headers, query strings, and request
 * bodies. Implementations that need framework-specific claims should read them from their trusted
 * authentication context, for example Spring Security's current {@code Authentication}.</p>
 */
public final class UniLogIdentityContext {
    private final String requestId;
    private final String method;
    private final String path;
    private final String principalName;
    private final String clientAddress;

    /**
     * Creates an immutable identity-resolution input.
     *
     * @param requestId validated request identifier
     * @param method HTTP method
     * @param path request path without query parameters
     * @param principalName authenticated container principal name, or {@code null}
     * @param clientAddress trusted client address, or {@code null}
     */
    public UniLogIdentityContext(String requestId,
                                 String method,
                                 String path,
                                 String principalName,
                                 String clientAddress) {
        this.requestId = optional("requestId", requestId, 256);
        this.method = optional("method", method, 32);
        this.path = optional("path", path, 8192);
        this.principalName = optional("principalName", principalName, 256);
        this.clientAddress = optional("clientAddress", clientAddress, 256);
    }

    /** @return request identifier, or {@code null} */
    public String getRequestId() {
        return requestId;
    }

    /** @return HTTP method, or {@code null} */
    public String getMethod() {
        return method;
    }

    /** @return request path without query data, or {@code null} */
    public String getPath() {
        return path;
    }

    /**
     * @return container principal name, or {@code null}; do not log it unless it is an approved
     * stable non-sensitive identifier
     */
    public String getPrincipalName() {
        return principalName;
    }

    /** @return client address resolved through UniLog's trusted proxy policy */
    public String getClientAddress() {
        return clientAddress;
    }

    private static String optional(String name, String value, int maximumLength) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new IllegalArgumentException(name + " exceeds " + maximumLength + " characters");
        }
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if (Character.isISOControl(character) || character == '\u2028' || character == '\u2029') {
                throw new IllegalArgumentException(name + " must be a single line");
            }
        }
        return normalized;
    }
}
