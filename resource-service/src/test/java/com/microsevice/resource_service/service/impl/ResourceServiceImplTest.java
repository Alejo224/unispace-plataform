package com.microsevice.resource_service.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.microsevice.resource_service.dto.ResourceRequest;
import com.microsevice.resource_service.dto.ResourceResponse;
import com.microsevice.resource_service.entity.Resource;
import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;
import com.microsevice.resource_service.exception.ResourceInUseException;
import com.microsevice.resource_service.exception.ResourceNotFoundException;
import com.microsevice.resource_service.mapper.ResourceMapper;
import com.microsevice.resource_service.repository.ResourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ResourceServiceImplTest {

	private static final Sort BY_ID = Sort.by("id");

	@Mock
	private ResourceRepository resourceRepository;

	private ResourceServiceImpl resourceService;

	@BeforeEach
	void setUp() {
		resourceService = new ResourceServiceImpl(resourceRepository, new ResourceMapper());
	}

	@Test
	void createResource_savesAndReturnsResponse() {
		when(resourceRepository.save(any(Resource.class))).thenAnswer(invocation -> {
			Resource resource = invocation.getArgument(0);
			ReflectionTestUtils.setField(resource, "id", 10L);
			return resource;
		});

		ResourceResponse response = resourceService.createResource(request());

		assertEquals(10L, response.id());
		assertEquals("Laboratorio de Redes", response.name());
		assertEquals(ResourceCategory.LABORATORIO, response.category());
		assertEquals(ResourceStatus.DISPONIBLE, response.status());
	}

	@Test
	void getResourceById_notFound_throws() {
		when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> resourceService.getResourceById(99L));
	}

	@Test
	void getAllResources_noFilters_usesFindAll() {
		when(resourceRepository.findAll(BY_ID)).thenReturn(List.of(existingResource(1L)));

		List<ResourceResponse> result = resourceService.getAllResources(null, null);

		assertEquals(1, result.size());
	}

	@Test
	void getAllResources_byCategory_usesCategoryQuery() {
		when(resourceRepository.findByCategory(ResourceCategory.EQUIPO, BY_ID)).thenReturn(List.of());

		resourceService.getAllResources(ResourceCategory.EQUIPO, null);

		verify(resourceRepository).findByCategory(ResourceCategory.EQUIPO, BY_ID);
	}

	@Test
	void getAllResources_byStatus_usesStatusQuery() {
		when(resourceRepository.findByStatus(ResourceStatus.EN_MANTENIMIENTO, BY_ID)).thenReturn(List.of());

		resourceService.getAllResources(null, ResourceStatus.EN_MANTENIMIENTO);

		verify(resourceRepository).findByStatus(ResourceStatus.EN_MANTENIMIENTO, BY_ID);
	}

	@Test
	void getAllResources_byCategoryAndStatus_usesCombinedQuery() {
		when(resourceRepository.findByCategoryAndStatus(ResourceCategory.SALA_ESTUDIO, ResourceStatus.DISPONIBLE,
				BY_ID)).thenReturn(List.of());

		resourceService.getAllResources(ResourceCategory.SALA_ESTUDIO, ResourceStatus.DISPONIBLE);

		verify(resourceRepository).findByCategoryAndStatus(ResourceCategory.SALA_ESTUDIO,
				ResourceStatus.DISPONIBLE, BY_ID);
	}

	@Test
	void updateResource_updatesFields() {
		Resource existing = existingResource(5L);
		when(resourceRepository.findById(5L)).thenReturn(Optional.of(existing));
		when(resourceRepository.save(existing)).thenReturn(existing);

		ResourceResponse response = resourceService.updateResource(5L, request());

		assertEquals("Laboratorio de Redes", response.name());
		assertEquals(ResourceCategory.LABORATORIO, response.category());
	}

	@Test
	void updateResource_notFound_throwsAndDoesNotSave() {
		when(resourceRepository.findById(99L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> resourceService.updateResource(99L, request()));

		verify(resourceRepository, never()).save(any(Resource.class));
	}

	@Test
	void deleteResource_removesResource() {
		Resource existing = existingResource(5L);
		when(resourceRepository.findById(5L)).thenReturn(Optional.of(existing));

		resourceService.deleteResource(5L);

		verify(resourceRepository).delete(existing);
		verify(resourceRepository).flush();
	}

	@Test
	void deleteResource_withBookings_throwsResourceInUse() {
		when(resourceRepository.findById(5L)).thenReturn(Optional.of(existingResource(5L)));
		doThrow(new DataIntegrityViolationException("fk_bookings_resources")).when(resourceRepository).flush();

		assertThrows(ResourceInUseException.class, () -> resourceService.deleteResource(5L));
	}

	@Test
	void deleteResource_notFound_throws() {
		when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> resourceService.deleteResource(99L));

		verify(resourceRepository, never()).delete(any(Resource.class));
	}

	private ResourceRequest request() {
		return new ResourceRequest("Laboratorio de Redes", ResourceCategory.LABORATORIO, ResourceStatus.DISPONIBLE);
	}

	private Resource existingResource(Long id) {
		Resource resource = new Resource();
		ReflectionTestUtils.setField(resource, "id", id);
		resource.setName("Nombre anterior");
		resource.setCategory(ResourceCategory.EQUIPO);
		resource.setStatus(ResourceStatus.FUERA_DE_SERVICIO);
		return resource;
	}

}