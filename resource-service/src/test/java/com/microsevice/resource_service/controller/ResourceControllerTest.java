package com.microsevice.resource_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.microsevice.resource_service.dto.ResourceRequest;
import com.microsevice.resource_service.dto.ResourceResponse;
import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;
import com.microsevice.resource_service.exception.GlobalExceptionHandler;
import com.microsevice.resource_service.exception.ResourceInUseException;
import com.microsevice.resource_service.exception.ResourceNotFoundException;
import com.microsevice.resource_service.service.ResourceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ResourceControllerTest {

	private static final String VALID_BODY = """
			{"name":"Laboratorio de Redes","category":"LABORATORIO","status":"DISPONIBLE"}
			""";

	@Mock
	private ResourceService resourceService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ResourceController(resourceService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void create_validBody_returns201() throws Exception {
		when(resourceService.createResource(any(ResourceRequest.class))).thenReturn(response(10L));

		mockMvc.perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.category").value("LABORATORIO"))
				.andExpect(jsonPath("$.status").value("DISPONIBLE"));
	}

	@Test
	void create_invalidBody_returns400WithFieldErrors() throws Exception {
		String body = """
				{"name":""}
				""";

		mockMvc.perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.name").exists())
				.andExpect(jsonPath("$.fieldErrors.category").exists())
				.andExpect(jsonPath("$.fieldErrors.status").exists());

		verifyNoInteractions(resourceService);
	}

	@Test
	void create_unknownCategory_returns400() throws Exception {
		String body = """
				{"name":"Sala","category":"CAFETERIA","status":"DISPONIBLE"}
				""";

		mockMvc.perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Malformed request body"));

		verifyNoInteractions(resourceService);
	}

	@Test
	void getAll_withoutFilters_returnsList() throws Exception {
		when(resourceService.getAllResources(null, null)).thenReturn(List.of(response(1L), response(2L)));

		mockMvc.perform(get("/api/resources"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(1));
	}

	@Test
	void getAll_withFilters_passesThemToService() throws Exception {
		when(resourceService.getAllResources(ResourceCategory.EQUIPO, ResourceStatus.DISPONIBLE))
				.thenReturn(List.of(response(3L)));

		mockMvc.perform(get("/api/resources").param("category", "EQUIPO").param("status", "DISPONIBLE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		verify(resourceService).getAllResources(ResourceCategory.EQUIPO, ResourceStatus.DISPONIBLE);
	}

	@Test
	void getAll_invalidFilterValue_returns400() throws Exception {
		mockMvc.perform(get("/api/resources").param("category", "CAFETERIA"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid value for parameter 'category'"));

		verifyNoInteractions(resourceService);
	}

	@Test
	void getById_notFound_returns404() throws Exception {
		when(resourceService.getResourceById(99L)).thenThrow(new ResourceNotFoundException(99L));

		mockMvc.perform(get("/api/resources/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("No se encontró el recurso con id:99"))
				.andExpect(jsonPath("$.path").value("/api/resources/99"));
	}

	@Test
	void update_validBody_returns200() throws Exception {
		when(resourceService.updateResource(any(Long.class), any(ResourceRequest.class))).thenReturn(response(1L));

		mockMvc.perform(put("/api/resources/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1));
	}

	@Test
	void delete_existingResource_returns204() throws Exception {
		mockMvc.perform(delete("/api/resources/1")).andExpect(status().isNoContent());

		verify(resourceService).deleteResource(1L);
	}

	@Test
	void delete_resourceWithBookings_returns409() throws Exception {
		doThrow(new ResourceInUseException(1L)).when(resourceService).deleteResource(1L);

		mockMvc.perform(delete("/api/resources/1")).andExpect(status().isConflict());
	}

	private ResourceResponse response(Long id) {
		return new ResourceResponse(id, "Laboratorio de Redes", ResourceCategory.LABORATORIO,
				ResourceStatus.DISPONIBLE);
	}

}