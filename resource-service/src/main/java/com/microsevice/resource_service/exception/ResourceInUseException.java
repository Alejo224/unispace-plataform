package com.microsevice.resource_service.exception;

public class ResourceInUseException extends RuntimeException {
    public ResourceInUseException(Long id) {
        super("No se pudo elimnar el recurso con id " + id);
    }
}
