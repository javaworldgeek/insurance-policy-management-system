
package com.company.insurance.filter;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class RequestLoggingFilterTest {

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    private static final String CORRELATION_ID_MDC_KEY =
            "correlationId";

    private RequestLoggingFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RequestLoggingFilter();
    }

    @AfterEach
    void cleanUp() {
        MDC.clear();
    }

    @Test
    void shouldReuseValidCorrelationId() throws Exception {

        String expectedCorrelationId = "test-123";

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setMethod("GET");
        request.setRequestURI("/api/v1/customers");
        request.addHeader(
                CORRELATION_ID_HEADER,
                expectedCorrelationId
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        AtomicReference<String> correlationIdDuringRequest =
                new AtomicReference<>();

        FilterChain filterChain = (req, res) ->
                correlationIdDuringRequest.set(
                        MDC.get(CORRELATION_ID_MDC_KEY)
                );

        filter.doFilter(request, response, filterChain);

        assertEquals(
                expectedCorrelationId,
                response.getHeader(CORRELATION_ID_HEADER)
        );

        assertEquals(
                expectedCorrelationId,
                correlationIdDuringRequest.get()
        );

        assertNull(MDC.get(CORRELATION_ID_MDC_KEY));
    }

    @Test
    void shouldGenerateCorrelationIdWhenHeaderIsMissing()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setMethod("GET");
        request.setRequestURI("/api/v1/customers");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        AtomicReference<String> correlationIdDuringRequest =
                new AtomicReference<>();

        FilterChain filterChain = (req, res) ->
                correlationIdDuringRequest.set(
                        MDC.get(CORRELATION_ID_MDC_KEY)
                );

        filter.doFilter(request, response, filterChain);

        String generatedCorrelationId =
                response.getHeader(CORRELATION_ID_HEADER);

        assertNotNull(generatedCorrelationId);

        assertDoesNotThrow(
                () -> UUID.fromString(generatedCorrelationId)
        );

        assertEquals(
                generatedCorrelationId,
                correlationIdDuringRequest.get()
        );

        assertNull(MDC.get(CORRELATION_ID_MDC_KEY));
    }

    @Test
    void shouldGenerateCorrelationIdWhenHeaderIsInvalid()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setMethod("GET");
        request.setRequestURI("/api/v1/customers");

        request.addHeader(
                CORRELATION_ID_HEADER,
                "invalid@123"
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        AtomicReference<String> correlationIdDuringRequest =
                new AtomicReference<>();

        FilterChain filterChain = (req, res) ->
                correlationIdDuringRequest.set(
                        MDC.get(CORRELATION_ID_MDC_KEY)
                );

        filter.doFilter(request, response, filterChain);

        String generatedCorrelationId =
                response.getHeader(CORRELATION_ID_HEADER);

        assertNotNull(generatedCorrelationId);

        assertDoesNotThrow(
                () -> UUID.fromString(generatedCorrelationId)
        );

        assertEquals(
                generatedCorrelationId,
                correlationIdDuringRequest.get()
        );

        assertNull(MDC.get(CORRELATION_ID_MDC_KEY));
    }
}