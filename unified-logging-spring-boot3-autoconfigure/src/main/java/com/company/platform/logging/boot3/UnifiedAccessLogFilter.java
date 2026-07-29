package com.company.platform.logging.boot3;

import com.company.platform.logging.AccessLogEvent;
import com.company.platform.logging.AccessLogger;
import com.company.platform.logging.LoggingConstants;
import com.company.platform.logging.LoggingSettings;
import com.company.platform.logging.MdcScope;
import com.company.platform.logging.RequestIdGenerator;
import com.company.platform.logging.TraceContextBridge;
import jakarta.servlet.AsyncContext;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

public final class UnifiedAccessLogFilter extends OncePerRequestFilter {
    private static final Pattern HEADER_NAME = Pattern.compile("[A-Za-z0-9-]{1,128}");

    private final AccessLogger accessLogger;
    private final RequestIdGenerator requestIdGenerator;
    private final String requestIdHeader;
    private final boolean responseRequestIdHeader;
    private final boolean trustForwardedHeaders;
    private final boolean includeUserAgent;
    private final List<String> excludedPaths;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public UnifiedAccessLogFilter(AccessLogger accessLogger, RequestIdGenerator requestIdGenerator,
                                  LoggingSettings.AccessSettings settings) {
        this.accessLogger = accessLogger;
        this.requestIdGenerator = requestIdGenerator;
        this.requestIdHeader = requireHeaderName(settings.getRequestIdHeader());
        this.responseRequestIdHeader = settings.isResponseRequestIdHeader();
        this.trustForwardedHeaders = settings.isTrustForwardedHeaders();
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
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    jakarta.servlet.FilterChain filterChain)
        throws ServletException, IOException {
        String supplied = request.getHeader(requestIdHeader);
        String requestId = requestIdGenerator.isValid(supplied) ? supplied : requestIdGenerator.generate();
        if (responseRequestIdHeader) {
            response.setHeader(requestIdHeader, requestId);
        }

        CompletionState state = new CompletionState(request, response, requestId);
        LinkedHashMap<String, String> context = new LinkedHashMap<String, String>(TraceContextBridge.capture());
        context.put(LoggingConstants.FIELD_REQUEST_ID, requestId);

        try (MdcScope ignored = MdcScope.open(context)) {
            try {
                filterChain.doFilter(request, response);
            } catch (IOException ex) {
                state.failed = true;
                throw ex;
            } catch (ServletException ex) {
                state.failed = true;
                throw ex;
            } catch (RuntimeException ex) {
                state.failed = true;
                throw ex;
            } catch (Error ex) {
                state.failed = true;
                throw ex;
            } finally {
                state.mergeCorrelation(TraceContextBridge.capture());
                if (request.isAsyncStarted()) {
                    try {
                        state.register(request.getAsyncContext());
                    } catch (IllegalStateException ex) {
                        state.complete();
                    }
                } else {
                    state.complete();
                }
            }
        }
    }

    private String requireHeaderName(String value) {
        if (value == null || !HEADER_NAME.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid company.logging.access.request-id-header: " + value);
        }
        return value;
    }

    private String clientAddress(HttpServletRequest request) {
        if (trustForwardedHeaders) {
            String forwarded = forwardedAddress(request.getHeader("Forwarded"));
            if (forwarded != null) {
                return forwarded;
            }
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.trim().isEmpty()) {
                String first = xff.split(",", 2)[0].trim();
                if (!first.isEmpty()) {
                    return normalizeAddress(first);
                }
            }
        }
        return request.getRemoteAddr();
    }

    private String forwardedAddress(String header) {
        if (header == null || header.trim().isEmpty()) {
            return null;
        }
        String firstElement = header.split(",", 2)[0];
        for (String parameter : firstElement.split(";")) {
            String trimmed = parameter.trim();
            if (trimmed.toLowerCase(Locale.ROOT).startsWith("for=")) {
                return normalizeAddress(trimmed.substring(4));
            }
        }
        return null;
    }

    private String normalizeAddress(String value) {
        String result = value.trim();
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            result = result.substring(1, result.length() - 1);
        }
        if (result.startsWith("_") || "unknown".equalsIgnoreCase(result)) {
            return null;
        }
        if (result.startsWith("[")) {
            int closing = result.indexOf(']');
            return closing > 1 ? result.substring(1, closing) : result;
        }
        int firstColon = result.indexOf(':');
        int lastColon = result.lastIndexOf(':');
        if (firstColon > 0 && firstColon == lastColon && result.substring(lastColon + 1).matches("[0-9]+")) {
            return result.substring(0, lastColon);
        }
        return result;
    }

    private String protocolVersion(String protocol) {
        if (protocol == null) {
            return null;
        }
        int slash = protocol.indexOf('/');
        return slash >= 0 && slash + 1 < protocol.length() ? protocol.substring(slash + 1) : protocol;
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

        private CompletionState(HttpServletRequest request, HttpServletResponse response, String requestId) {
            this.request = request;
            this.response = response;
            this.requestId = requestId;
            mergeCorrelation(TraceContextBridge.capture());
        }

        private void mergeCorrelation(Map<String, String> correlation) {
            if (correlation == null) {
                return;
            }
            String trace = correlation.get(LoggingConstants.FIELD_TRACE_ID);
            String span = correlation.get(LoggingConstants.FIELD_SPAN_ID);
            if (trace != null) this.traceId = trace;
            if (span != null) this.spanId = span;
        }

        private void register(AsyncContext asyncContext) {
            if (!listenerRegistered.compareAndSet(false, true)) {
                return;
            }
            asyncContext.addListener(new AsyncListener() {
                @Override public void onComplete(AsyncEvent event) { complete(); }
                @Override public void onTimeout(AsyncEvent event) { failed = true; complete(); }
                @Override public void onError(AsyncEvent event) { failed = true; complete(); }
                @Override public void onStartAsync(AsyncEvent event) {
                    event.getAsyncContext().addListener(this);
                }
            });
        }

        private void complete() {
            if (!completed.compareAndSet(false, true)) {
                return;
            }
            Object routeAttribute = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            AccessLogEvent event = AccessLogEvent.builder()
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
                .userAgent(includeUserAgent ? request.getHeader("User-Agent") : null)
                .requestFailed(failed)
                .build();
            accessLogger.log(event);
        }
    }
}
