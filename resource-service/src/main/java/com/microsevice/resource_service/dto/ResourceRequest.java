package com.microsevice.resource_service.dto;

import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResourceRequest(
        @NotBlank(message = "El nombre del recurso es obligatorio")
        @Size(max = 120, message = "El nombre del recurso no puede superar los 120 caracteres") String name,

        @NotNull(message = "La categoría es obligatoria")
        ResourceCategory category,

        ResourceStatus status
) {
    public ResourceRequest {
       if (name != null) {
           name = name.trim();
       }
       if (status == null) {
           status = ResourceStatus.DISPONIBLE;
       }
    }
}
