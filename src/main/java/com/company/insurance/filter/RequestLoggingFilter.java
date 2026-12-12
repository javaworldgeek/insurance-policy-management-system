
package com.company.insurance.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(RequestLoggingFilter.class);

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    private static final String CORRELATION_ID_MDC_KEY =
            "correlationId";

    private static final Pattern VALID_CORRELATION_ID =
            Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        long startTime = System.nanoTime();

        String correlationId = getCorrelationId(request);

        // Store correlation ID in MDC
        MDC.put(CORRELATION_ID_MDC_KEY, correlationId);

        // Return correlation ID to the client
        response.setHeader(CORRELATION_ID_HEADER, correlationId);

        String method = request.getMethod();
        String uri = request.getRequestURI();

        try {

            log.info(
                    "Incoming request | method={} | uri={}",
                    method,
                    uri
            );

            filterChain.doFilter(request, response);

        } finally {

            long duration =
                    (System.nanoTime() - startTime) / 1_000_000;

            int status = response.getStatus();

            log.info(
                    "Request completed | method={} | uri={} | status={} | duration={}ms",
                    method,
                    uri,
                    status,
                    duration
            );

            // Always clean MDC because servlet threads are reused
            MDC.remove(CORRELATION_ID_MDC_KEY);
        }
    }

    private String getCorrelationId(HttpServletRequest request) {

        String correlationId =
                request.getHeader(CORRELATION_ID_HEADER);

        if (correlationId != null
                && VALID_CORRELATION_ID.matcher(correlationId).matches()) {

            return correlationId;
        }

        return UUID.randomUUID().toString();
    }
}