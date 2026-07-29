/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Resolves client addresses through forwarding headers only when the direct peer is trusted.
 *
 * <p>The resolver walks the forwarding chain from right to left. Each hop is accepted only while
 * the current peer belongs to an explicitly configured trusted CIDR. Malformed, oversized, or
 * excessively long headers fail closed to the direct peer address.</p>
 */
public final class TrustedProxyClientAddressResolver implements ClientAddressResolver {
    public static final int DEFAULT_MAX_HEADER_LENGTH = 8192;
    public static final int DEFAULT_MAX_HOPS = 32;
    public static final int MAX_TRUSTED_PROXY_CIDRS = 256;

    private final List<CidrBlock> trustedNetworks;
    private final int maxHeaderLength;
    private final int maxHops;

    /**
     * Creates a resolver using conservative header and hop limits.
     *
     * @param trustedProxyCidrs trusted proxy IPv4 or IPv6 CIDR blocks
     */
    public TrustedProxyClientAddressResolver(List<String> trustedProxyCidrs) {
        this(trustedProxyCidrs, DEFAULT_MAX_HEADER_LENGTH, DEFAULT_MAX_HOPS);
    }

    /**
     * Creates a resolver with explicit defensive limits.
     *
     * @param trustedProxyCidrs trusted proxy IPv4 or IPv6 CIDR blocks
     * @param maxHeaderLength maximum accepted length of either forwarding header
     * @param maxHops maximum accepted number of forwarding hops
     */
    public TrustedProxyClientAddressResolver(List<String> trustedProxyCidrs,
                                             int maxHeaderLength,
                                             int maxHops) {
        if (trustedProxyCidrs == null || trustedProxyCidrs.isEmpty()) {
            throw new IllegalArgumentException(
                "trustedProxyCidrs must not be empty when forwarding headers are enabled"
            );
        }
        if (trustedProxyCidrs.size() > MAX_TRUSTED_PROXY_CIDRS) {
            throw new IllegalArgumentException(
                "trustedProxyCidrs must not contain more than " + MAX_TRUSTED_PROXY_CIDRS + " entries"
            );
        }
        if (maxHeaderLength < 256 || maxHeaderLength > 65536) {
            throw new IllegalArgumentException("maxHeaderLength must be between 256 and 65536");
        }
        if (maxHops < 1 || maxHops > 256) {
            throw new IllegalArgumentException("maxHops must be between 1 and 256");
        }
        List<CidrBlock> parsed = new ArrayList<CidrBlock>(trustedProxyCidrs.size());
        for (String cidr : trustedProxyCidrs) {
            parsed.add(CidrBlock.parse(cidr));
        }
        this.trustedNetworks = Collections.unmodifiableList(parsed);
        this.maxHeaderLength = maxHeaderLength;
        this.maxHops = maxHops;
    }

    @Override
    public String resolve(String remoteAddress, String forwardedHeader, String xForwardedForHeader) {
        String directPeer = ClientAddressSupport.normalize(remoteAddress);
        if (directPeer == null || !isTrusted(directPeer)) {
            return directPeer;
        }

        List<String> chain;
        if (hasText(forwardedHeader)) {
            chain = parseForwarded(forwardedHeader);
        } else if (hasText(xForwardedForHeader)) {
            chain = parseXForwardedFor(xForwardedForHeader);
        } else {
            return directPeer;
        }
        if (chain == null || chain.isEmpty()) {
            return directPeer;
        }

        String current = directPeer;
        for (int i = chain.size() - 1; i >= 0; i--) {
            if (!isTrusted(current)) {
                return current;
            }
            current = chain.get(i);
        }
        return current;
    }

    private List<String> parseForwarded(String header) {
        if (!validHeaderLength(header)) {
            return null;
        }
        List<String> elements = splitQuoted(header, ',');
        if (elements == null || elements.size() > maxHops) {
            return null;
        }
        List<String> addresses = new ArrayList<String>(elements.size());
        for (String element : elements) {
            String address = null;
            List<String> parameters = splitQuoted(element, ';');
            if (parameters == null) {
                return null;
            }
            for (String parameter : parameters) {
                int equals = parameter.indexOf('=');
                if (equals <= 0) {
                    continue;
                }
                String name = parameter.substring(0, equals).trim().toLowerCase(Locale.ROOT);
                if ("for".equals(name)) {
                    if (address != null) {
                        return null;
                    }
                    address = ClientAddressSupport.normalize(parameter.substring(equals + 1));
                }
            }
            if (address == null) {
                return null;
            }
            addresses.add(address);
        }
        return addresses;
    }

    private List<String> parseXForwardedFor(String header) {
        if (!validHeaderLength(header)) {
            return null;
        }
        String[] values = header.split(",", -1);
        if (values.length > maxHops) {
            return null;
        }
        List<String> addresses = new ArrayList<String>(values.length);
        for (String value : values) {
            String address = ClientAddressSupport.normalize(value);
            if (address == null) {
                return null;
            }
            addresses.add(address);
        }
        return addresses;
    }

    private List<String> splitQuoted(String value, char delimiter) {
        List<String> result = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (escaped) {
                current.append(character);
                escaped = false;
            } else if (character == '\\' && quoted) {
                current.append(character);
                escaped = true;
            } else if (character == '"') {
                quoted = !quoted;
                current.append(character);
            } else if (character == delimiter && !quoted) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        if (quoted || escaped) {
            return null;
        }
        result.add(current.toString());
        return result;
    }

    private boolean isTrusted(String address) {
        InetAddress parsed = ClientAddressSupport.parseNumeric(address);
        if (parsed == null) {
            return false;
        }
        for (CidrBlock network : trustedNetworks) {
            if (network.contains(parsed)) {
                return true;
            }
        }
        return false;
    }

    private boolean validHeaderLength(String header) {
        return header != null && header.length() <= maxHeaderLength;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /** Immutable numeric CIDR matcher without DNS resolution. */
    private static final class CidrBlock {
        private final byte[] network;
        private final int prefixLength;

        private CidrBlock(byte[] network, int prefixLength) {
            this.network = network;
            this.prefixLength = prefixLength;
        }

        private static CidrBlock parse(String value) {
            if (value == null || value.trim().isEmpty()) {
                throw new IllegalArgumentException("Trusted proxy CIDR must not be blank");
            }
            String trimmed = value.trim();
            int slash = trimmed.indexOf('/');
            String addressValue = slash < 0 ? trimmed : trimmed.substring(0, slash);
            InetAddress address = ClientAddressSupport.parseNumeric(addressValue);
            if (address == null) {
                throw new IllegalArgumentException("Invalid trusted proxy address: " + value);
            }
            int bitLength = address.getAddress().length * 8;
            int prefix = bitLength;
            if (slash >= 0) {
                if (slash == trimmed.length() - 1 || trimmed.indexOf('/', slash + 1) >= 0) {
                    throw new IllegalArgumentException("Invalid trusted proxy CIDR: " + value);
                }
                try {
                    prefix = Integer.parseInt(trimmed.substring(slash + 1));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Invalid trusted proxy CIDR: " + value, ex);
                }
            }
            if (prefix < 0 || prefix > bitLength) {
                throw new IllegalArgumentException("Trusted proxy CIDR prefix is out of range: " + value);
            }
            byte[] network = address.getAddress().clone();
            maskHostBits(network, prefix);
            return new CidrBlock(network, prefix);
        }

        private boolean contains(InetAddress address) {
            byte[] candidate = address.getAddress();
            if (candidate.length != network.length) {
                return false;
            }
            int fullBytes = prefixLength / 8;
            int partialBits = prefixLength % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (candidate[i] != network[i]) {
                    return false;
                }
            }
            if (partialBits == 0) {
                return true;
            }
            int mask = 0xFF << (8 - partialBits);
            return (candidate[fullBytes] & mask) == (network[fullBytes] & mask);
        }

        private static void maskHostBits(byte[] address, int prefixLength) {
            int fullBytes = prefixLength / 8;
            int partialBits = prefixLength % 8;
            if (partialBits != 0 && fullBytes < address.length) {
                int mask = 0xFF << (8 - partialBits);
                address[fullBytes] = (byte) (address[fullBytes] & mask);
                fullBytes++;
            }
            for (int i = fullBytes; i < address.length; i++) {
                address[i] = 0;
            }
        }
    }
}
