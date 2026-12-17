package com.microsevice.resource_service.mapper;

import com.microsevice.resource_service.dto.ResourceRequest;
import com.microsevice.resource_service.dto.ResourceResponse;
import com.microsevice.resource_service.entity.Resource;
import org.springframework.stereotype.Component;

@Component
public class ResourceMapper {

    public Resource toEntity(ResourceRequest request) {
        if (request == null) {
            return null;
        }
        Resource resource = new Resource();
        updateEntity(resource, request);
        return resource;
    }

    public void updateEntity(Resource resource, ResourceRequest request) {
        if ( resource == null || request == null) {
            return;
        }
        resource.setName(request.name());
        resource.setCategory(request.category());
        resource.setStatus(request.status());
    }

    public ResourceResponse toResponse(Resource resource) {
        if (resource == null) {
            return null;
        }
        return new ResourceResponse(
                resource.getId(),
                resource.getName(),
                resource.getCategory(),
                resource.getStatus()
        );
    }
}
