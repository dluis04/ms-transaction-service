package com.challengebank.transaction.logging;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import org.jboss.logmanager.MDC;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CorrelationIdFilterTest {

    CorrelationIdFilter filter;

    @Mock
    ContainerRequestContext requestContext;

    @Mock
    ContainerResponseContext responseContext;

    MultivaluedMap<String, String> requestHeaders = new MultivaluedHashMap<>();
    MultivaluedMap<String, Object> responseHeaders = new MultivaluedHashMap<>();

    @BeforeEach
    void setUp() {
        filter = new CorrelationIdFilter();
        MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
        lenient().when(requestContext.getHeaders()).thenReturn(requestHeaders);
        lenient().when(responseContext.getHeaders()).thenReturn(responseHeaders);
    }

    @AfterEach
    void tearDown() {
        MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    }

    @Test
    void testFilter_request_withExistingCorrelationId() {
        when(requestContext.getHeaderString(CorrelationIdFilter.CORRELATION_ID_HEADER))
                .thenReturn("existing-correlation-id");

        filter.filter(requestContext);

        assertEquals("existing-correlation-id", requestHeaders.getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER));
    }

    @Test
    void testFilter_request_withoutCorrelationId() {
        when(requestContext.getHeaderString(CorrelationIdFilter.CORRELATION_ID_HEADER)).thenReturn(null);

        filter.filter(requestContext);

        assertNotNull(requestHeaders.getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER));
    }

    @Test
    void testFilter_request_withBlankCorrelationId() {
        when(requestContext.getHeaderString(CorrelationIdFilter.CORRELATION_ID_HEADER)).thenReturn("  ");

        filter.filter(requestContext);

        String correlationId = requestHeaders.getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER);
        assertNotNull(correlationId);
        assertFalse(correlationId.isBlank());
    }

    @Test
    void testFilter_response_propagatesCorrelationId() {
        when(requestContext.getHeaderString(CorrelationIdFilter.CORRELATION_ID_HEADER))
                .thenReturn("test-correlation-id");

        filter.filter(requestContext);
        filter.filter(requestContext, responseContext);

        assertEquals("test-correlation-id", responseHeaders.getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER));
    }

    @Test
    void testFilter_response_withoutCorrelationIdInMDC() {
        filter.filter(requestContext, responseContext);

        // Should not throw and should handle null gracefully
        verify(responseContext, never()).getHeaders();
    }
}
