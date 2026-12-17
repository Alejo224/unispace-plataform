package com.microservice.user_service.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long id) {
        super("Usuario No encontrado con el id: " + id);
    }
}
