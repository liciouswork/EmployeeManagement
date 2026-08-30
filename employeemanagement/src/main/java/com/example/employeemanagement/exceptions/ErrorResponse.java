package com.example.employeemanagement.exceptions;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class ErrorResponse {

    private int status;
    private String error;              // HTTP reason phrase, e.g. "Not Found"
    private String message;
    private String path;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    private String correlationId;

    // Populated only for validation failures — field name -> message
    private Map<String, String> fieldErrors;
}
