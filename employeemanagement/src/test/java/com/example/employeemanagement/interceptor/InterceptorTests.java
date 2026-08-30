package com.example.employeemanagement.interceptor;

import com.example.employeemanagement.config.WebMvcConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

public class InterceptorTests {

    private CorrelationIdInterceptor correlationIdInterceptor;
    private RequestLoggingInterceptor requestLoggingInterceptor;

    @BeforeEach
    void setUp() {
        correlationIdInterceptor = new CorrelationIdInterceptor();
        requestLoggingInterceptor = new RequestLoggingInterceptor();
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    void testCorrelationIdInterceptor_generatesNewIdWhenMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/departments");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean result = correlationIdInterceptor.preHandle(request, response, new Object());

        assertTrue(result);
        String correlationId = response.getHeader(CorrelationIdInterceptor.CORRELATION_ID_HEADER);
        assertNotNull(correlationId);
        assertFalse(correlationId.isEmpty());

        assertEquals(correlationId, request.getAttribute(CorrelationIdInterceptor.REQUEST_CORRELATION_ID_ATTR));
        assertEquals(correlationId, MDC.get(CorrelationIdInterceptor.MDC_CORRELATION_ID_KEY));

        correlationIdInterceptor.afterCompletion(request, response, new Object(), null);
        assertNull(MDC.get(CorrelationIdInterceptor.MDC_CORRELATION_ID_KEY));
    }

    @Test
    void testCorrelationIdInterceptor_preservesIncomingCorrelationId() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/employees");
        String customCorrelationId = "custom-corr-id-99999";
        request.addHeader(CorrelationIdInterceptor.CORRELATION_ID_HEADER, customCorrelationId);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean result = correlationIdInterceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertEquals(customCorrelationId, response.getHeader(CorrelationIdInterceptor.CORRELATION_ID_HEADER));
        assertEquals(customCorrelationId, request.getAttribute(CorrelationIdInterceptor.REQUEST_CORRELATION_ID_ATTR));
        assertEquals(customCorrelationId, MDC.get(CorrelationIdInterceptor.MDC_CORRELATION_ID_KEY));

        correlationIdInterceptor.afterCompletion(request, response, new Object(), null);
        assertNull(MDC.get(CorrelationIdInterceptor.MDC_CORRELATION_ID_KEY));
    }

    @Test
    void testCorrelationIdInterceptor_fallbackToRequestId() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/titles");
        String customRequestId = "req-id-777";
        request.addHeader(CorrelationIdInterceptor.REQUEST_ID_HEADER, customRequestId);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean result = correlationIdInterceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertEquals(customRequestId, response.getHeader(CorrelationIdInterceptor.CORRELATION_ID_HEADER));
        assertEquals(customRequestId, MDC.get(CorrelationIdInterceptor.MDC_CORRELATION_ID_KEY));
    }

    @Test
    void testRequestLoggingInterceptor_recordsExecutionTimeAndUser() throws InterruptedException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/employees");
        request.setQueryString("active=true");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "arvind",
                "password",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        boolean result = requestLoggingInterceptor.preHandle(request, response, new Object());
        assertTrue(result);

        assertNotNull(request.getAttribute(RequestLoggingInterceptor.START_TIME_ATTR));
        assertEquals("arvind", MDC.get(RequestLoggingInterceptor.MDC_USER_KEY));

        Thread.sleep(10);

        requestLoggingInterceptor.afterCompletion(request, response, new Object(), null);

        String responseTime = response.getHeader(RequestLoggingInterceptor.RESPONSE_TIME_HEADER);
        assertNotNull(responseTime);
        long duration = Long.parseLong(responseTime);
        assertTrue(duration >= 5);

        assertNull(MDC.get(RequestLoggingInterceptor.MDC_USER_KEY));
    }

    @Test
    void testRequestLoggingInterceptor_anonymousUserFallback() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/departments");
        MockHttpServletResponse response = new MockHttpServletResponse();

        requestLoggingInterceptor.preHandle(request, response, new Object());
        assertEquals("anonymous", MDC.get(RequestLoggingInterceptor.MDC_USER_KEY));

        requestLoggingInterceptor.afterCompletion(request, response, new Object(), null);
        assertNull(MDC.get(RequestLoggingInterceptor.MDC_USER_KEY));
    }

    @Test
    void testWebMvcConfig_registersInterceptors() {
        WebMvcConfig webMvcConfig = new WebMvcConfig(correlationIdInterceptor, requestLoggingInterceptor);
        InterceptorRegistry registry = new InterceptorRegistry();

        assertDoesNotThrow(() -> webMvcConfig.addInterceptors(registry));
    }
}
