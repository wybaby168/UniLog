/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.spring.boot3;

import dev.flyfish.unilog.api.AccessLogEvent;
import dev.flyfish.unilog.api.AccessLogPublisher;
import dev.flyfish.unilog.api.AuditContext;
import dev.flyfish.unilog.config.LoggingSettings;
import dev.flyfish.unilog.context.TraceContextBridge;
import dev.flyfish.unilog.http.AccessLogFailureHandler;
import dev.flyfish.unilog.http.ClientAddressResolver;
import dev.flyfish.unilog.http.UniLogHttpAttributes;
import dev.flyfish.unilog.internal.LoggingConstants;
import dev.flyfish.unilog.security.GuardedRequestIdGenerator;
import dev.flyfish.unilog.security.RequestIdGenerator;
import jakarta.servlet.AsyncContext;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Publishes exactly one access completion event for synchronous and asynchronous Servlet requests.
 *
 * <p>The filter runs only on the original request dispatch. When asynchronous processing starts, a
 * Servlet listener owns completion accounting across redispatches. Publication is fail-open: a
 * logging backend failure is delegated to {@link AccessLogFailureHandler} and never changes the
 * business response that has already completed.</p>
 */
public final class UniLogAccessFilter extends OncePerRequestFilter {
    private final AccessLogPublisher accessLogPublisher;
    private final AccessLogFailureHandler failureHandler;
    private final RequestIdGenerator requestIdGenerator;
    private final ClientAddressResolver clientAddressResolver;
    private final boolean includeUserAgent;
    private final List<String> excludedPaths;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * Creates the request completion filter.
     *
     * @param accessLogPublisher access-event publication port
     * @param failureHandler fail-open publication failure handler
     * @param requestIdGenerator fallback request identifier strategy
     * @param clientAddressResolver trusted client-address strategy
     * @param settings access-log settings
     */
    public UniLogAccessFilter(AccessLogPublisher accessLogPublisher,
                              AccessLogFailureHandler failureHandler,
                              RequestIdGenerator requestIdGenerator,
                              ClientAddressResolver clientAddressResolver,
                              LoggingSettings.AccessSettings settings) {
        if (accessLogPublisher == null) {
            throw new IllegalArgumentException("accessLogPublisher must not be null");
        }
        if (failureHandler == null) {
            throw new IllegalArgumentException("failureHandler must not be null");
        }
        if (requestIdGenerator == null) {
            throw new IllegalArgumentException("requestIdGenerator must not be null");
        }
        if (clientAddressResolver == null) {
            throw new IllegalArgumentException("clientAddressResolver must not be null");
        }
        if (settings == null) {
            throw new IllegalArgumentException("settings must not be null");
        }
        this.accessLogPublisher = accessLogPublisher;
        this.failureHandler = failureHandler;
        this.requestIdGenerator = new GuardedRequestIdGenerator(requestIdGenerator);
        this.clientAddressResolver = clientAddressResolver;
        this.includeUserAgent = settings.isIncludeUserAgent();
        this.excludedPaths = new ArrayList<String>(settings.getExcludedPaths());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        for (String pattern : excludedPaths) {
            if (pattern != null && pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return true;
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
        throws ServletException, IOException {
        CompletionState state = new CompletionState(request, response, resolveRequestId(request));
        try {
            filterChain.doFilter(request, response);
        } catch (IOException ex) {
            state.markFailed();
            throw ex;
        } catch (ServletException ex) {
            state.markFailed();
            throw ex;
        } catch (RuntimeException ex) {
            state.markFailed();
            throw ex;
        } catch (Error ex) {
            state.markFailed();
            throw ex;
        } finally {
            state.finish();
        }
    }

    private String resolveRequestId(HttpServletRequest request) {
        Object value = request.getAttribute(UniLogHttpAttributes.REQUEST_ID);
        if (value instanceof String && requestIdGenerator.isValid((String) value)) {
            return (String) value;
        }
        String generated = requestIdGenerator.generate();
        request.setAttribute(UniLogHttpAttributes.REQUEST_ID, generated);
        return generated;
    }

    private String clientAddress(HttpServletRequest request) {
        return clientAddressResolver.resolve(
            request.getRemoteAddr(),
            request.getHeader("Forwarded"),
            request.getHeader("X-Forwarded-For")
        );
    }

    private String protocolVersion(String protocol) {
        if (protocol == null) {
            return null;
        }
        int slash = protocol.indexOf('/');
        return slash >= 0 && slash + 1 < protocol.length()
            ? protocol.substring(slash + 1)
            : protocol;
    }

    private final class CompletionState {
        private final HttpServletRequest request;
        private final HttpServletResponse response;
        private final String requestId;
        private final long startedNanos = System.nanoTime();
        private final AtomicBoolean completed = new AtomicBoolean();
        private final AtomicBoolean listenerRegistered = new AtomicBoolean();
        private volatile boolean failed;
        private volatile String traceId;
        private volatile String spanId;

        private CompletionState(HttpServletRequest request,
                                HttpServletResponse response,
                                String requestId) {
            this.request = request;
            this.response = response;
            this.requestId = requestId;
            try {
                mergeCorrelation(TraceContextBridge.capture());
            } catch (RuntimeException failure) {
                safelyHandleFailure(null, failure);
            }
        }

        private void markFailed() {
            failed = true;
        }

        private void mergeCorrelation(Map<String, String> correlation) {
            if (correlation == null) {
                return;
            }
            String trace = correlation.get(LoggingConstants.FIELD_TRACE_ID);
            String span = correlation.get(LoggingConstants.FIELD_SPAN_ID);
            if (trace != null) {
                traceId = trace;
            }
            if (span != null) {
                spanId = span;
            }
        }

        private void register(AsyncContext asyncContext) {
            if (!listenerRegistered.compareAndSet(false, true)) {
                return;
            }
            asyncContext.addListener(new AsyncListener() {
                @Override
                public void onComplete(AsyncEvent event) {
                    complete();
                }

                @Override
                public void onTimeout(AsyncEvent event) {
                    markFailed();
                    complete();
                }

                @Override
                public void onError(AsyncEvent event) {
                    markFailed();
                    complete();
                }

                @Override
                public void onStartAsync(AsyncEvent event) {
                    try {
                        event.getAsyncContext().addListener(this);
                    } catch (RuntimeException failure) {
                        markFailed();
                        completeAfterInfrastructureFailure(failure);
                    }
                }
            });
        }

        private void finish() {
            try {
                mergeCorrelation(TraceContextBridge.capture());
                if (request.isAsyncStarted()) {
                    register(request.getAsyncContext());
                } else {
                    complete();
                }
            } catch (RuntimeException failure) {
                completeAfterInfrastructureFailure(failure);
            }
        }

        private void complete() {
            if (!completed.compareAndSet(false, true)) {
                return;
            }
            AccessLogEvent event = null;
            try {
                event = buildEvent();
                accessLogPublisher.publish(event);
            } catch (RuntimeException failure) {
                safelyHandleFailure(event, failure);
            }
        }

        private void completeAfterInfrastructureFailure(RuntimeException failure) {
            if (completed.compareAndSet(false, true)) {
                safelyHandleFailure(null, failure);
            }
        }

        private AccessLogEvent buildEvent() {
            Object routeAttribute = request.getAttribute(
                HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE
            );
            Object contextAttribute = request.getAttribute(UniLogHttpAttributes.AUDIT_CONTEXT);
            AuditContext auditContext = contextAttribute instanceof AuditContext
                ? (AuditContext) contextAttribute
                : null;
            return AccessLogEvent.builder()
                .method(request.getMethod())
                .path(request.getRequestURI())
                .route(routeAttribute == null ? null : String.valueOf(routeAttribute))
                .status(response.getStatus())
                .durationNanos(Math.max(0L, System.nanoTime() - startedNanos))
                .clientAddress(clientAddress(request))
                .protocolVersion(protocolVersion(request.getProtocol()))
                .requestId(requestId)
                .traceId(traceId)
                .spanId(spanId)
                .auditContext(auditContext)
                .userAgent(includeUserAgent ? request.getHeader("User-Agent") : null)
                .requestFailed(failed)
                .build();
        }

        private void safelyHandleFailure(AccessLogEvent event, RuntimeException failure) {
            try {
                failureHandler.handle(event, failure);
            } catch (RuntimeException ignored) {
                // Custom diagnostics must never replace the already completed business response.
            }
        }
    }
}
