package com.example.employeemanagement.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Collection;

// Aspect for structured logging of service calls, results, and exceptions with sensitive data masking
@Slf4j
@Aspect
@Component
public class ServiceLoggingAspect {

    @Pointcut("execution(* com.example.employeemanagement.service..*.*(..))")
    public void serviceMethods() {
    }

    @Before("serviceMethods()")
    public void logServiceEntry(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String className = signature.getDeclaringType().getSimpleName();
        String methodName = signature.getName();
        String[] paramNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();

        StringBuilder formattedArgs = new StringBuilder();
        if (paramNames != null && args != null) {
            for (int i = 0; i < args.length; i++) {
                if (i > 0) formattedArgs.append(", ");
                String paramName = (i < paramNames.length) ? paramNames[i] : "arg" + i;
                formattedArgs.append(paramName).append("=").append(sanitizeArg(paramName, args[i]));
            }
        }

        log.info("Service Call: {}.{}({})", className, methodName, formattedArgs);
    }

    @AfterReturning(pointcut = "serviceMethods()", returning = "result")
    public void logServiceSuccess(JoinPoint joinPoint, Object result) {
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        log.info("Service Return: {}.{}() -> {}", className, methodName, summarizeResult(result));
    }

    @AfterThrowing(pointcut = "serviceMethods()", throwing = "ex")
    public void logServiceException(JoinPoint joinPoint, Throwable ex) {
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        log.warn("Service Exception: {}.{}() threw {} [message: {}]",
                className, methodName, ex.getClass().getSimpleName(), ex.getMessage());
    }

    private String sanitizeArg(String paramName, Object arg) {
        if (arg == null) {
            return "null";
        }
        if (paramName != null && (paramName.toLowerCase().contains("password") || paramName.toLowerCase().contains("secret"))) {
            return "[PROTECTED]";
        }
        String className = arg.getClass().getSimpleName();
        if (className.toLowerCase().contains("credential") || className.toLowerCase().contains("password")) {
            return "[PROTECTED_" + className + "]";
        }
        return arg.toString();
    }

    private String summarizeResult(Object result) {
        if (result == null) {
            return "null";
        }
        if (result instanceof Collection<?> coll) {
            return "Collection(size=" + coll.size() + ")";
        }
        if (result instanceof Page<?> page) {
            return "Page(elements=" + page.getNumberOfElements() + ", total=" + page.getTotalElements() + ", totalPages=" + page.getTotalPages() + ")";
        }
        if (result instanceof byte[] bytes) {
            return "byte[" + bytes.length + "]";
        }
        return result.toString();
    }
}
