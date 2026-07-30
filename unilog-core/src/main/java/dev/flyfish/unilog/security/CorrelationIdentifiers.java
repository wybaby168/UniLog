/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.security;

import java.util.regex.Pattern;

/**
 * Validates correlation identifiers before they are accepted from request headers or MDC aliases.
 *
 * <p>The validator deliberately accepts only bounded, single-line identifiers. Trace and span
 * identifiers follow the hexadecimal widths used by W3C Trace Context, while request identifiers
 * permit a conservative set of characters used by common gateways.</p>
 */
public final class CorrelationIdentifiers {
    private static final Pattern REQUEST_ID =
        Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{7,127}");
    private static final Pattern TRACE_ID = Pattern.compile("(?i)(?:[0-9a-f]{16}|[0-9a-f]{32})");
    private static final Pattern SPAN_ID = Pattern.compile("(?i)[0-9a-f]{16}");

    private CorrelationIdentifiers() {
    }

    /**
     * Returns whether a request identifier is safe to echo and store in log correlation fields.
     *
     * @param candidate identifier supplied by a client, gateway, or application component
     * @return {@code true} when the identifier is bounded and contains only approved characters
     */
    public static boolean isRequestId(String candidate) {
        return candidate != null && REQUEST_ID.matcher(candidate).matches();
    }

    /**
     * Returns whether a trace or transaction identifier has a supported nonzero hexadecimal form.
     *
     * @param candidate trace or transaction identifier
     * @return {@code true} for a valid 16- or 32-hex-character nonzero identifier
     */
    public static boolean isTraceId(String candidate) {
        return candidate != null && TRACE_ID.matcher(candidate).matches() && !isAllZeros(candidate);
    }

    /**
     * Returns whether a span identifier has the supported nonzero hexadecimal form.
     *
     * @param candidate span identifier
     * @return {@code true} for a valid 16-hex-character nonzero identifier
     */
    public static boolean isSpanId(String candidate) {
        return candidate != null && SPAN_ID.matcher(candidate).matches() && !isAllZeros(candidate);
    }

    private static boolean isAllZeros(String value) {
        for (int index = 0; index < value.length(); index++) {
            if (value.charAt(index) != '0') {
                return false;
            }
        }
        return true;
    }
}
