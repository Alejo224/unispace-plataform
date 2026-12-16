package com.microservice.user_service.exception;

public class UserInUseException extends RuntimeException {
    public UserInUseException(String message) {
        super(message);
    }
}
