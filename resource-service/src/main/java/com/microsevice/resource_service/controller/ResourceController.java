package com.microsevice.resource_service.controller;

import java.util.List;

import com.microsevice.resource_service.dto.ResourceRequest;
import com.microsevice.resource_service.dto.ResourceResponse;
import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;
import com.microsevice.resource_service.service.ResourceService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {

	private final ResourceService resourceService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ResourceResponse create(@Valid @RequestBody ResourceRequest request) {
		return resourceService.createResource(request);
	}

	@GetMapping
	public List<ResourceResponse> getAll(@RequestParam(required = false) ResourceCategory category,
			@RequestParam(required = false) ResourceStatus status) {
		return resourceService.getAllResources(category, status);
	}

	@GetMapping("/{id}")
	public ResourceResponse getById(@PathVariable Long id) {
		return resourceService.getResourceById(id);
	}

	@PutMapping("/{id}")
	public ResourceResponse update(@PathVariable Long id, @Valid @RequestBody ResourceRequest request) {
		return resourceService.updateResource(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		resourceService.deleteResource(id);
	}

}
