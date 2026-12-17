package com.microservice.user_service.exception;

public class DuplicateUserException extends RuntimeException {
    public DuplicateUserException(String message, String value) {
        super(message + " duplicado " + value);
    }
}
