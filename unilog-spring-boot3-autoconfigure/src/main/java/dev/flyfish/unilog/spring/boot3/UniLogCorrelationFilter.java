/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot3;

import dev.flyfish.unilog.config.LoggingSettings;
import dev.flyfish.unilog.context.MdcScope;
import dev.flyfish.unilog.context.TraceContextBridge;
import dev.flyfish.unilog.http.UniLogHttpAttributes;
import dev.flyfish.unilog.internal.LoggingConstants;
import dev.flyfish.unilog.security.GuardedRequestIdGenerator;
import dev.flyfish.unilog.security.RequestIdGenerator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.regex.Pattern;

/**
 * Establishes a validated request identifier and MDC scope for request, async, and error dispatches.
 *
 * <p>This filter is intentionally separate from access-event completion accounting. A Servlet
 * request may be dispatched more than once, while exactly one access completion event must be
 * published for the original request.</p>
 */
public final class UniLogCorrelationFilter extends OncePerRequestFilter {
    private static final Pattern HEADER_NAME = Pattern.compile("[A-Za-z0-9-]{1,128}");

    private final RequestIdGenerator requestIdGenerator;
    private final String requestIdHeader;
    private final boolean responseRequestIdHeader;

    /**
     * Creates the correlation filter from validated UniLog access settings.
     *
     * @param requestIdGenerator request identifier strategy
     * @param settings access-log settings
     */
    public UniLogCorrelationFilter(RequestIdGenerator requestIdGenerator,
                                   LoggingSettings.AccessSettings settings) {
        if (requestIdGenerator == null) {
            throw new IllegalArgumentException("requestIdGenerator must not be null");
        }
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }
        this.requestIdGenerator = new GuardedRequestIdGenerator(requestIdGenerator);
        this.requestIdHeader = requireHeaderName(settings.getRequestIdHeader());
        this.responseRequestIdHeader = settings.isResponseRequestIdHeader();
    }

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return false;
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
        throws ServletException, IOException {
        String requestId = resolveRequestId(request);
        request.setAttribute(UniLogHttpAttributes.REQUEST_ID, requestId);
        if (responseRequestIdHeader) {
            response.setHeader(requestIdHeader, requestId);
        }

        LinkedHashMap<String, String> context = captureCorrelationContext();
        context.put(LoggingConstants.FIELD_REQUEST_ID, requestId);
        MdcScope scope = openScope(context);
        Throwable requestFailure = null;
        try {
            filterChain.doFilter(request, response);
        } catch (IOException failure) {
            requestFailure = failure;
            throw failure;
        } catch (ServletException failure) {
            requestFailure = failure;
            throw failure;
        } catch (RuntimeException failure) {
            requestFailure = failure;
            throw failure;
        } catch (Error failure) {
            requestFailure = failure;
            throw failure;
        } finally {
            closeScope(scope, requestFailure);
        }
    }

    private LinkedHashMap<String, String> captureCorrelationContext() {
        try {
            return new LinkedHashMap<String, String>(TraceContextBridge.capture());
        } catch (RuntimeException ignored) {
            return new LinkedHashMap<String, String>();
        }
    }

    private MdcScope openScope(LinkedHashMap<String, String> context) {
        try {
            return MdcScope.open(context);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private void closeScope(MdcScope scope, Throwable requestFailure) {
        if (scope == null) {
            return;
        }
        try {
            scope.close();
        } catch (RuntimeException closeFailure) {
            if (requestFailure != null) {
                requestFailure.addSuppressed(closeFailure);
            }
            // Correlation cleanup must not replace a successful business response.
        }
    }

    private String resolveRequestId(HttpServletRequest request) {
        Object existing = request.getAttribute(UniLogHttpAttributes.REQUEST_ID);
        if (existing instanceof String && requestIdGenerator.isValid((String) existing)) {
            return (String) existing;
        }
        String supplied = request.getHeader(requestIdHeader);
        return requestIdGenerator.isValid(supplied) ? supplied : requestIdGenerator.generate();
    }

    private String requireHeaderName(String value) {
        if (value == null || !HEADER_NAME.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Invalid flyfish.unilog.access.request-id-header: " + value
            );
        }
        return value;
    }
}
