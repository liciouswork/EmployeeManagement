package com.example.employeemanagement.exceptions;

public class EntityNotFoundException extends AppException {

    public EntityNotFoundException(String entityName, String fieldName, Object fieldValue) {
        super(String.format("%s with %s '%s' could not be found", entityName, fieldName, fieldValue));
    }

    public EntityNotFoundException(String message) {
        super(message);
    }
}
