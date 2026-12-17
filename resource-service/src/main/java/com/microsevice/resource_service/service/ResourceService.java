package com.microsevice.resource_service.service;

import com.microsevice.resource_service.dto.ResourceRequest;
import com.microsevice.resource_service.dto.ResourceResponse;
import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;

import java.util.List;

public interface ResourceService {
    ResourceResponse createResource(ResourceRequest request);
    List<ResourceResponse> getAllResources(ResourceCategory category, ResourceStatus status);
    ResourceResponse getResourceById(Long id);
    ResourceResponse updateResource(Long id, ResourceRequest request);
    void deleteResource(Long id);
}
