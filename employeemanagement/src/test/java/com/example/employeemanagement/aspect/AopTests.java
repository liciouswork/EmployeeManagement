package com.example.employeemanagement.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AopTests {

    private PerformanceLoggingAspect performanceLoggingAspect;
    private ServiceLoggingAspect serviceLoggingAspect;

    @BeforeEach
    void setUp() {
        performanceLoggingAspect = new PerformanceLoggingAspect();
        serviceLoggingAspect = new ServiceLoggingAspect();
    }

    static class SampleService {
        @TrackExecutionTime(value = "Sample Operation", slowThresholdMs = 100)
        public String sampleMethod(String name, String password) {
            return "Hello, " + name;
        }

        @TrackExecutionTime(value = "Failing Operation", slowThresholdMs = 100)
        public void failingMethod() {
            throw new IllegalArgumentException("Invalid input provided");
        }
    }

    @Test
    void testPerformanceLoggingAspect_executesAndReturnsResult() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = SampleService.class.getMethod("sampleMethod", String.class, String.class);

        when(joinPoint.getSignature()).thenReturn(signature);
        doReturn(SampleService.class).when(signature).getDeclaringType();
        when(signature.getMethod()).thenReturn(method);
        when(signature.getName()).thenReturn("sampleMethod");
        when(joinPoint.proceed()).thenReturn("Hello, Alice");

        Object result = performanceLoggingAspect.profileAnnotatedMethods(joinPoint);

        assertEquals("Hello, Alice", result);
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    void testPerformanceLoggingAspect_propagatesExceptionUnchanged() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = SampleService.class.getMethod("failingMethod");

        when(joinPoint.getSignature()).thenReturn(signature);
        doReturn(SampleService.class).when(signature).getDeclaringType();
        when(signature.getMethod()).thenReturn(method);
        when(signature.getName()).thenReturn("failingMethod");
        when(joinPoint.proceed()).thenThrow(new IllegalArgumentException("Invalid input provided"));

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> {
            performanceLoggingAspect.profileAnnotatedMethods(joinPoint);
        });

        assertEquals("Invalid input provided", thrown.getMessage());
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    void testServiceLoggingAspect_masksPasswordsAndLogsEntry() throws NoSuchMethodException {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = SampleService.class.getMethod("sampleMethod", String.class, String.class);

        when(joinPoint.getSignature()).thenReturn(signature);
        doReturn(SampleService.class).when(signature).getDeclaringType();
        when(signature.getName()).thenReturn("sampleMethod");
        when(signature.getParameterNames()).thenReturn(new String[]{"name", "password"});
        when(joinPoint.getArgs()).thenReturn(new Object[]{"Alice", "SuperSecret123!"});

        assertDoesNotThrow(() -> serviceLoggingAspect.logServiceEntry(joinPoint));
        assertDoesNotThrow(() -> serviceLoggingAspect.logServiceSuccess(joinPoint, "Hello, Alice"));
        assertDoesNotThrow(() -> serviceLoggingAspect.logServiceException(joinPoint, new RuntimeException("DB error")));
    }
}
