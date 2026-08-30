package com.example.employeemanagement.config;

import com.example.employeemanagement.interceptor.CorrelationIdInterceptor;
import com.example.employeemanagement.interceptor.RequestLoggingInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Web MVC Configuration for registering Spring MVC Interceptors
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final CorrelationIdInterceptor correlationIdInterceptor;
    private final RequestLoggingInterceptor requestLoggingInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Order 1: Correlation ID extraction and MDC population
        registry.addInterceptor(correlationIdInterceptor)
                .addPathPatterns("/**")
                .order(1);

        // Order 2: Request execution logging and latency tracking
        registry.addInterceptor(requestLoggingInterceptor)
                .addPathPatterns("/**")
                .order(2);
    }
}
