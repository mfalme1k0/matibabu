package com.matibabu.backend.config;

import com.github.f4b6a3.uuid.UuidCreator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Ensures that every incoming HTTP request can be uniquely identified in application logs.
// Without a correlation ID, log entries from concurrent requests can become interleaved,
// making it difficult to trace errors and understand what happened during a particular request.
// This filter provides a consistent way to correlate log entries belonging to the same request.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LoggingCorrelationIdFilter extends OncePerRequestFilter {

    private static final String CORRELATION_ID = "correlationId";
    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

    // Generates a time-ordered UUID for the incoming request, stores it in SLF4J MDC
    // so that subsequent log entries can include it,
    // and exposes it through the X-Correlation-ID response header for troubleshooting.
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String correlationId = UuidCreator.getTimeOrderedEpoch().toString();

        try {
            MDC.put(CORRELATION_ID, correlationId);
            response.setHeader(CORRELATION_ID_HEADER, correlationId);

            filterChain.doFilter(request, response);
        } finally {
            // The MDC entry is removed after request processing,
            // to prevent it from leaking into subsequent requests handled by the same thread.
            MDC.remove(CORRELATION_ID);
        }
    }
}
