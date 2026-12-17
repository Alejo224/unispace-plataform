package com.microservice.user_service.exception;

public class UserInUseException extends RuntimeException {
    public UserInUseException(Long id) {
        super("Usuario en uso id: " + id);
    }
}
