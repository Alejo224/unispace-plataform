package com.microsevice.resource_service.dto;

import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;

public record ResourceResponse(
        Long id,
        String name,
        ResourceCategory category,
        ResourceStatus status
) {
}
