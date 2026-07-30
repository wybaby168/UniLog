/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

/**
 * Resolves the client address exclusively from the direct TCP peer.
 *
 * <p>This is the secure default because externally supplied forwarding headers are ignored.</p>
 */
public final class DirectClientAddressResolver implements ClientAddressResolver {
    @Override
    public String resolve(String remoteAddress, String forwardedHeader, String xForwardedForHeader) {
        return ClientAddressSupport.normalize(remoteAddress);
    }
}
