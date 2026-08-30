package com.example.employeemanagement.exceptions;

public class EntityAlreadyExistsException extends AppException {

    public EntityAlreadyExistsException(String entityName, String fieldName, Object fieldValue) {
        super(String.format("%s with %s '%s' already exists in the system", entityName, fieldName, fieldValue));
    }

    public EntityAlreadyExistsException(String message) {
        super(message);
    }
}
