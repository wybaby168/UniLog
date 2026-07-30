/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.http;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Numeric IP parsing utilities shared by client-address resolver implementations.
 *
 * <p>Host names are intentionally rejected to avoid DNS lookups on request-processing threads.</p>
 */
final class ClientAddressSupport {
    private ClientAddressSupport() {
    }

    static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String result = value.trim();
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            result = result.substring(1, result.length() - 1).trim();
        }
        if (result.isEmpty() || result.startsWith("_") || "unknown".equalsIgnoreCase(result)) {
            return null;
        }
        if (result.startsWith("[")) {
            int closing = result.indexOf(']');
            if (closing <= 1) {
                return null;
            }
            String suffix = result.substring(closing + 1);
            if (!suffix.isEmpty() && !isPortSuffix(suffix)) {
                return null;
            }
            result = result.substring(1, closing);
        } else {
            int firstColon = result.indexOf(':');
            int lastColon = result.lastIndexOf(':');
            if (firstColon > 0 && firstColon == lastColon) {
                String suffix = result.substring(lastColon + 1);
                if (isDecimal(suffix)) {
                    result = result.substring(0, lastColon);
                }
            }
        }
        return parseNumeric(result) == null ? null : result;
    }

    static InetAddress parseNumeric(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        if (value.indexOf(':') >= 0) {
            if (!value.matches("[0-9A-Fa-f:.]+")) {
                return null;
            }
            try {
                InetAddress address = InetAddress.getByName(value);
                return address instanceof Inet6Address ? address : null;
            } catch (UnknownHostException ex) {
                return null;
            }
        }
        if (!value.matches("[0-9.]+")) {
            return null;
        }
        String[] octets = value.split("\\.", -1);
        if (octets.length != 4) {
            return null;
        }
        byte[] bytes = new byte[4];
        for (int i = 0; i < octets.length; i++) {
            if (octets[i].isEmpty() || octets[i].length() > 3) {
                return null;
            }
            int parsed;
            try {
                parsed = Integer.parseInt(octets[i]);
            } catch (NumberFormatException ex) {
                return null;
            }
            if (parsed < 0 || parsed > 255) {
                return null;
            }
            bytes[i] = (byte) parsed;
        }
        try {
            return InetAddress.getByAddress(bytes);
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    private static boolean isPortSuffix(String value) {
        return value.length() >= 2 && value.charAt(0) == ':' && isDecimal(value.substring(1));
    }

    private static boolean isDecimal(String value) {
        if (value.isEmpty() || value.length() > 5) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        try {
            int port = Integer.parseInt(value);
            return port >= 0 && port <= 65535;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
