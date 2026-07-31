/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

/**
 * Resolves an authenticated business identity for application, access, and audit correlation.
 *
 * <p>Applications register one provider as a Spring bean. Return an {@link AuditContext} whose
 * actor type is {@code user} or {@code admin} to make the stable actor identifier available as
 * {@code user.id}. Returning {@code null} denotes an anonymous request. The HTTP adapter always
 * replaces {@code client.address} with the result of its trusted proxy policy.</p>
 *
 * <p>Implementations must never return passwords, tokens, raw session identifiers, or directly
 * identifying profile data as business fields.</p>
 */
public interface UniLogIdentityProvider {
    /**
     * Resolves the current request identity.
     *
     * @param context safe request projection and trusted client address
     * @return validated audit context, or {@code null} for an anonymous request
     */
    AuditContext resolveIdentity(UniLogIdentityContext context);
}
