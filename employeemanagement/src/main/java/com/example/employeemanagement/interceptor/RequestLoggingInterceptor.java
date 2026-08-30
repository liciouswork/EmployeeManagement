package com.example.employeemanagement.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

// Logs incoming request metadata, client IP, authenticated user, and response execution time
@Slf4j
@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {

    public static final String START_TIME_ATTR = "startTime";
    public static final String RESPONSE_TIME_HEADER = "X-Response-Time-Millis";
    public static final String MDC_USER_KEY = "user";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        long startTime = System.currentTimeMillis();
        request.setAttribute(START_TIME_ATTR, startTime);

        String username = extractAuthenticatedUser();
        if (StringUtils.hasText(username)) {
            MDC.put(MDC_USER_KEY, username);
        } else {
            MDC.put(MDC_USER_KEY, "anonymous");
        }

        String clientIp = extractClientIp(request);
        String requestUri = request.getRequestURI();
        if (StringUtils.hasText(request.getQueryString())) {
            requestUri = requestUri + "?" + request.getQueryString();
        }

        log.info("Incoming Request: {} {} | Client IP: {} | User: {}",
                request.getMethod(), requestUri, clientIp, MDC.get(MDC_USER_KEY));

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Long startTime = (Long) request.getAttribute(START_TIME_ATTR);
        long duration = (startTime != null) ? (System.currentTimeMillis() - startTime) : 0;

        // Injects elapsed time in milliseconds into the response header
        response.setHeader(RESPONSE_TIME_HEADER, String.valueOf(duration));

        int status = response.getStatus();
        String method = request.getMethod();
        String uri = request.getRequestURI();

        if (ex != null) {
            log.error("Completed Request: {} {} -> Status {} in {} ms [Exception: {}]",
                    method, uri, status, duration, ex.getMessage());
        } else {
            log.info("Completed Request: {} {} -> Status {} in {} ms",
                    method, uri, status, duration);
        }

        // Clean up MDC user context
        MDC.remove(MDC_USER_KEY);
    }

    private String extractAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equalsIgnoreCase(authentication.getName())) {
            return authentication.getName();
        }
        return null;
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xForwardedFor)) {
            // In case of multiple proxies, first IP is the original client IP
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
