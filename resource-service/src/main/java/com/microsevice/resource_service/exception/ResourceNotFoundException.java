package com.microsevice.resource_service.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(Long id) {
        super("No se encontró el recurso con id:" + id);
    }
}
