/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot3;

import dev.flyfish.unilog.api.AuditContext;
import dev.flyfish.unilog.api.UniLogIdentityContext;
import dev.flyfish.unilog.api.UniLogIdentityProvider;
import dev.flyfish.unilog.context.MdcScope;
import dev.flyfish.unilog.http.AccessLogFailureHandler;
import dev.flyfish.unilog.http.ClientAddressResolver;
import dev.flyfish.unilog.http.UniLogHttpAttributes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.Principal;

/**
 * Resolves the authenticated business identity and scopes it over downstream application logs.
 *
 * <p>The provider runs at most once per Servlet request. Async and error redispatches reuse the
 * immutable request attribute and reopen the MDC scope. Resolution is fail-open so identity
 * infrastructure cannot replace a business response.</p>
 */
public final class UniLogIdentityFilter extends OncePerRequestFilter {
    private final UniLogIdentityProvider identityProvider;
    private final ClientAddressResolver clientAddressResolver;
    private final AccessLogFailureHandler failureHandler;

    /**
     * Creates the authenticated identity filter.
     *
     * @param identityProvider application identity adapter
     * @param clientAddressResolver trusted client-address policy
     * @param failureHandler fail-open diagnostic handler
     */
    public UniLogIdentityFilter(UniLogIdentityProvider identityProvider,
                                ClientAddressResolver clientAddressResolver,
                                AccessLogFailureHandler failureHandler) {
        if (identityProvider == null) {
            throw new IllegalArgumentException("identityProvider must not be null");
        }
        if (clientAddressResolver == null) {
            throw new IllegalArgumentException("clientAddressResolver must not be null");
        }
        if (failureHandler == null) {
            throw new IllegalArgumentException("failureHandler must not be null");
        }
        this.identityProvider = identityProvider;
        this.clientAddressResolver = clientAddressResolver;
        this.failureHandler = failureHandler;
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
        AuditContext auditContext = resolveContext(request);
        MdcScope scope = openScope(auditContext);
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

    private AuditContext resolveContext(HttpServletRequest request) {
        Object existing = request.getAttribute(UniLogHttpAttributes.AUDIT_CONTEXT);
        if (existing instanceof AuditContext) {
            return (AuditContext) existing;
        }
        if (Boolean.TRUE.equals(request.getAttribute(UniLogHttpAttributes.IDENTITY_RESOLVED))) {
            return null;
        }

        request.setAttribute(UniLogHttpAttributes.IDENTITY_RESOLVED, Boolean.TRUE);
        try {
            String clientAddress = clientAddressResolver.resolve(
                request.getRemoteAddr(),
                request.getHeader("Forwarded"),
                request.getHeader("X-Forwarded-For")
            );
            Principal principal = request.getUserPrincipal();
            Object requestIdValue = request.getAttribute(UniLogHttpAttributes.REQUEST_ID);
            AuditContext resolved = identityProvider.resolveIdentity(new UniLogIdentityContext(
                requestIdValue instanceof String ? (String) requestIdValue : null,
                request.getMethod(),
                request.getRequestURI(),
                principal == null ? null : principal.getName(),
                clientAddress
            ));
            if (resolved != null) {
                resolved = resolved.withSourceAddress(clientAddress);
                request.setAttribute(UniLogHttpAttributes.AUDIT_CONTEXT, resolved);
            }
            return resolved;
        } catch (RuntimeException failure) {
            safelyHandleFailure(failure);
            return null;
        }
    }

    private MdcScope openScope(AuditContext context) {
        if (context == null) {
            return null;
        }
        try {
            return context.openScope();
        } catch (RuntimeException failure) {
            safelyHandleFailure(failure);
            return null;
        }
    }

    private void closeScope(MdcScope scope, Throwable requestFailure) {
        if (scope == null) {
            return;
        }
        try {
            scope.close();
        } catch (RuntimeException failure) {
            if (requestFailure == null) {
                safelyHandleFailure(failure);
            } else {
                requestFailure.addSuppressed(failure);
            }
        }
    }

    private void safelyHandleFailure(RuntimeException failure) {
        try {
            failureHandler.handle(null, failure);
        } catch (RuntimeException ignored) {
            // Identity diagnostics must never change the business response.
        }
    }
}
