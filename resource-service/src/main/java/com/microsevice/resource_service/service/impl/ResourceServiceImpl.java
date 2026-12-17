package com.microsevice.resource_service.service.impl;

import java.util.List;

import com.microsevice.resource_service.dto.ResourceRequest;
import com.microsevice.resource_service.dto.ResourceResponse;
import com.microsevice.resource_service.entity.Resource;
import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;
import com.microsevice.resource_service.exception.ResourceInUseException;
import com.microsevice.resource_service.exception.ResourceNotFoundException;
import com.microsevice.resource_service.mapper.ResourceMapper;
import com.microsevice.resource_service.repository.ResourceRepository;
import com.microsevice.resource_service.service.ResourceService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ResourceServiceImpl implements ResourceService {

	private static final Sort BY_ID = Sort.by("id");

	private final ResourceRepository resourceRepository;
	private final ResourceMapper resourceMapper;

	@Override
	@Transactional
	public ResourceResponse createResource(ResourceRequest request) {
		Resource saved = resourceRepository.save(resourceMapper.toEntity(request));
		return resourceMapper.toResponse(saved);
	}

	@Override
	public List<ResourceResponse> getAllResources(ResourceCategory category, ResourceStatus status) {
		List<Resource> resources;
		if (category != null && status != null) {
			resources = resourceRepository.findByCategoryAndStatus(category, status, BY_ID);
		} else if (category != null) {
			resources = resourceRepository.findByCategory(category, BY_ID);
		} else if (status != null) {
			resources = resourceRepository.findByStatus(status, BY_ID);
		} else {
			resources = resourceRepository.findAll(BY_ID);
		}
		return resources.stream().map(resourceMapper::toResponse).toList();
	}

	@Override
	public ResourceResponse getResourceById(Long id) {
		return resourceMapper.toResponse(findResource(id));
	}

	@Override
	@Transactional
	public ResourceResponse updateResource(Long id, ResourceRequest request) {
		Resource resource = findResource(id);
		resourceMapper.updateEntity(resource, request);
		return resourceMapper.toResponse(resourceRepository.save(resource));
	}

	@Override
	@Transactional
	public void deleteResource(Long id) {
		Resource resource = findResource(id);
		try {
			resourceRepository.delete(resource);
			resourceRepository.flush();
		} catch (DataIntegrityViolationException ex) {
			throw new ResourceInUseException(id);
		}
	}

	private Resource findResource(Long id) {
		return resourceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(id));
	}

}
