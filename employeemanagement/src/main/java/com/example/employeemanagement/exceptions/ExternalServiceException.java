package com.example.employeemanagement.exceptions;

public class ExternalServiceException extends AppException {

    public ExternalServiceException(String serviceName, String message) {
        super(String.format("External service '%s' failure: %s", serviceName, message));
    }

    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
