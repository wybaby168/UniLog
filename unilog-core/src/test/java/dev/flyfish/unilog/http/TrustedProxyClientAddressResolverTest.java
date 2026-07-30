/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifies trusted-proxy boundary enforcement for IPv4 and IPv6 forwarding chains. */
class TrustedProxyClientAddressResolverTest {
    @Test
    void ignoresForwardingHeadersFromUntrustedPeers() {
        ClientAddressResolver resolver = new TrustedProxyClientAddressResolver(
            Collections.singletonList("10.0.0.0/8")
        );

        assertEquals("203.0.113.10", resolver.resolve(
            "203.0.113.10", null, "198.51.100.20"
        ));
    }

    @Test
    void walksTrustedProxyChainFromRightToLeft() {
        ClientAddressResolver resolver = new TrustedProxyClientAddressResolver(
            Arrays.asList("10.0.0.0/8", "192.168.0.0/16")
        );

        assertEquals("198.51.100.20", resolver.resolve(
            "10.0.0.5", null, "198.51.100.20, 192.168.1.10"
        ));
    }

    @Test
    void parsesQuotedForwardedIpv6Addresses() {
        ClientAddressResolver resolver = new TrustedProxyClientAddressResolver(
            Collections.singletonList("2001:db8:1::/48")
        );

        assertEquals("2001:db8:ffff::20", resolver.resolve(
            "2001:db8:1::5", "for=\"[2001:db8:ffff::20]:443\"", null
        ));
    }

    @Test
    void rejectsEmptyTrustConfiguration() {
        assertThrows(IllegalArgumentException.class,
            () -> new TrustedProxyClientAddressResolver(Collections.<String>emptyList()));
    }
}
