package com.example.employeemanagement.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;

// Aspect measuring execution duration for methods annotated with @TrackExecutionTime
@Slf4j
@Aspect
@Component
public class PerformanceLoggingAspect {

    @Pointcut("@annotation(com.example.employeemanagement.aspect.TrackExecutionTime)")
    public void trackExecutionTimeAnnotation() {
    }

    @Pointcut("@within(com.example.employeemanagement.aspect.TrackExecutionTime)")
    public void trackExecutionTimeClassAnnotation() {
    }

    @Around("trackExecutionTimeAnnotation() || trackExecutionTimeClassAnnotation()")
    public Object profileAnnotatedMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        String className = signature.getDeclaringType().getSimpleName();
        String methodName = method.getName();

        // Resolve annotation (from method first, then enclosing class)
        TrackExecutionTime annotation = AnnotationUtils.findAnnotation(method, TrackExecutionTime.class);
        if (annotation == null) {
            annotation = AnnotationUtils.findAnnotation(signature.getDeclaringType(), TrackExecutionTime.class);
        }

        String operationLabel = (annotation != null && StringUtils.hasText(annotation.value()))
                ? annotation.value()
                : className + "." + methodName + "()";

        long slowThresholdMs = (annotation != null) ? annotation.slowThresholdMs() : 500;

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - start;

            if (duration >= slowThresholdMs) {
                log.warn("SLOW OPERATION DETECTED: [{}] took {} ms (threshold: {} ms)",
                        operationLabel, duration, slowThresholdMs);
            } else {
                log.info("Performance: [{}] executed in {} ms", operationLabel, duration);
            }

            return result;
        } catch (Throwable ex) {
            long duration = System.currentTimeMillis() - start;
            log.error("Performance: [{}] failed after {} ms with exception: {}",
                    operationLabel, duration, ex.getMessage());
            throw ex;
        }
    }
}
