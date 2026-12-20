package com.matibabu.backend.config;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LoggingCorrelationIdFilterTest {

    private static final String CORRELATION_ID = "correlationId";
    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

    private final LoggingCorrelationIdFilter filter = new LoggingCorrelationIdFilter();

    @AfterEach
    void clearCorrelationIdFromMdc() {
        MDC.remove(CORRELATION_ID);
    }

    @Test
    void generatesUuidV7CorrelationId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        String correlationId = response.getHeader(CORRELATION_ID_HEADER);

        assertNotNull(correlationId);

        UUID uuid = UUID.fromString(correlationId);
        assertEquals(7, uuid.version());
    }

    @Test
    void exposesCorrelationIdInResponseHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> correlationIdDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response,
                (req, res) -> correlationIdDuringRequest.set(MDC.get(CORRELATION_ID)));

        assertNotNull(response.getHeader(CORRELATION_ID_HEADER));
        assertEquals(
                correlationIdDuringRequest.get(),
                response.getHeader(CORRELATION_ID_HEADER)
        );
    }

    @Test
    void makesCorrelationIdAvailableInMdcDuringRequestProcessing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> correlationIdDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response,
                (req, res) -> correlationIdDuringRequest.set(MDC.get(CORRELATION_ID)));

        assertNotNull(correlationIdDuringRequest.get());
    }

    @Test
    void clearsMdcAfterSuccessfulRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) ->
                assertNotNull(MDC.get(CORRELATION_ID))
        );

        assertNull(MDC.get(CORRELATION_ID));
    }

    @Test
    void clearsMdcWhenRequestProcessingFails() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ServletException.class, () ->
                filter.doFilter(request, response, (req, res) -> {
                    assertNotNull(MDC.get(CORRELATION_ID));
                    throw new ServletException("Request processing failed");
                })
        );

        assertNull(MDC.get(CORRELATION_ID));
    }

    @Test
    void generatesUniqueCorrelationIdsForSeparateRequests() throws Exception {
        MockHttpServletRequest firstRequest =
                new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();

        MockHttpServletRequest secondRequest =
                new MockHttpServletRequest("GET", "/api/patients");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();

        filter.doFilter(firstRequest, firstResponse, (req, res) -> {});
        filter.doFilter(secondRequest, secondResponse, (req, res) -> {});

        String firstCorrelationId = firstResponse.getHeader(CORRELATION_ID_HEADER);
        String secondCorrelationId = secondResponse.getHeader(CORRELATION_ID_HEADER);

        assertNotNull(firstCorrelationId);
        assertNotNull(secondCorrelationId);
        assertNotEquals(firstCorrelationId, secondCorrelationId);
    }
}