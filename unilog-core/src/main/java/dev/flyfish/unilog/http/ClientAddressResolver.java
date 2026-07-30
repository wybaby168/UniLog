/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

/**
 * Strategy used by HTTP adapters to determine the effective client IP address.
 *
 * <p>The contract is deliberately servlet-neutral so the same trust policy can be reused by
 * Spring Boot 2, Spring Boot 3+, gateways, and non-Servlet transports.</p>
 */
public interface ClientAddressResolver {
    /**
     * Resolves the effective client address for one inbound request.
     *
     * @param remoteAddress direct TCP peer address reported by the server
     * @param forwardedHeader RFC 7239 {@code Forwarded} header, if present
     * @param xForwardedForHeader legacy {@code X-Forwarded-For} header, if present
     * @return normalized numeric client address, or {@code null} when no valid address exists
     */
    String resolve(String remoteAddress, String forwardedHeader, String xForwardedForHeader);
}
