package ru.dbocharov.assessment.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {
    public static final String ATTRIBUTE_NAME = "traceId";
    public static final String HEADER_NAME = "X-Trace-Id";

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String traceId = (String) request.getAttribute(ATTRIBUTE_NAME);
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
            request.setAttribute(ATTRIBUTE_NAME, traceId);
        }
        response.setHeader(HEADER_NAME, traceId);

        String previousTraceId = MDC.get(ATTRIBUTE_NAME);
        MDC.put(ATTRIBUTE_NAME, traceId);
        long startedAt = System.nanoTime();
        boolean completed = false;
        try {
            filterChain.doFilter(request, response);
            completed = true;
        } finally {
            try {
                long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;
                if (completed) {
                    log.info("HTTP {} {} status={} durationMs={}",
                            request.getMethod(), request.getRequestURI(),
                            response.getStatus(), elapsedMs);
                } else {
                    log.warn("HTTP {} {} failed durationMs={}",
                            request.getMethod(), request.getRequestURI(), elapsedMs);
                }
            } finally {
                if (previousTraceId == null) {
                    MDC.remove(ATTRIBUTE_NAME);
                } else {
                    MDC.put(ATTRIBUTE_NAME, previousTraceId);
                }
            }
        }
    }

    @Override
    protected void doFilterNestedErrorDispatch(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        doFilterInternal(request, response, filterChain);
    }
}
