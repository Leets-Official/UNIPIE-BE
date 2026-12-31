package com.unipie.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class HttpRequestLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String REQUEST_ID_MDC_KEY = "requestId";

    private static final Logger LOGGER = LoggerFactory.getLogger(HttpRequestLoggingFilter.class);
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return false;
        }
        return "/favicon.ico".equals(uri)
                || "/swagger-ui".equals(uri)
                || "/swagger-ui.html".equals(uri)
                || uri.startsWith("/swagger-ui/")
                || "/v3/api-docs".equals(uri)
                || "/v3/api-docs.yaml".equals(uri)
                || uri.startsWith("/v3/api-docs/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestId = resolveRequestId(request.getHeader(REQUEST_ID_HEADER));
        long startNanos = System.nanoTime();
        boolean failed = true;

        MDC.put(REQUEST_ID_MDC_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            filterChain.doFilter(request, response);
            failed = false;
        } finally {
            try {
                int status = failed && response.getStatus() < HttpServletResponse.SC_INTERNAL_SERVER_ERROR
                        ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR
                        : response.getStatus();
                long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
                logRequest(request.getMethod(), request.getRequestURI(), status, durationMs);
            } finally {
                MDC.remove(REQUEST_ID_MDC_KEY);
            }
        }
    }

    private String resolveRequestId(String headerValue) {
        if (headerValue != null && SAFE_REQUEST_ID.matcher(headerValue).matches()) {
            return headerValue;
        }
        return UUID.randomUUID().toString();
    }

    private void logRequest(String method, String uri, int status, long durationMs) {
        if (status >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR) {
            LOGGER.error("HTTP {} {} -> {} ({}ms)", method, uri, status, durationMs);
        } else if (status >= HttpServletResponse.SC_BAD_REQUEST) {
            LOGGER.warn("HTTP {} {} -> {} ({}ms)", method, uri, status, durationMs);
        } else {
            LOGGER.info("HTTP {} {} -> {} ({}ms)", method, uri, status, durationMs);
        }
    }
}
