package com.microservice.user_service.controller;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.microservice.user_service.dto.UserRequest;
import com.microservice.user_service.dto.UserResponse;
import com.microservice.user_service.entity.Role;
import com.microservice.user_service.exception.DuplicateUserException;
import com.microservice.user_service.exception.GlobalExceptionHandler;
import com.microservice.user_service.exception.UserInUseException;
import com.microservice.user_service.exception.UserNotFoundException;
import com.microservice.user_service.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

	private static final String VALID_BODY = """
			{"studentCode":"2023100","name":"Pedro Pérez","email":"pedro.perez@unispace.test","role":"ESTUDIANTE"}
			""";

	@Mock
	private UserService userService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void create_validBody_returns201() throws Exception {
		when(userService.createUser(any(UserRequest.class))).thenReturn(response(10L));

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.email").value("pedro.perez@unispace.test"))
				.andExpect(jsonPath("$.role").value("ESTUDIANTE"));
	}

	@Test
	void create_invalidBody_returns400WithFieldErrors() throws Exception {
		String body = """
				{"name":"","email":"not-an-email"}
				""";

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.name").exists())
				.andExpect(jsonPath("$.fieldErrors.email").exists())
				.andExpect(jsonPath("$.fieldErrors.role").exists());

		verifyNoInteractions(userService);
	}

	@Test
	void create_unknownRole_returns400() throws Exception {
		String body = """
				{"name":"Pedro","email":"pedro@unispace.test","role":"SUPERUSER"}
				""";

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Malformed request body"));

		verifyNoInteractions(userService);
	}

	@Test
	void create_duplicateEmail_returns409() throws Exception {
		when(userService.createUser(any(UserRequest.class)))
				.thenThrow(new DuplicateUserException("email", "pedro.perez@unispace.test"));

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void create_studentWithoutStudentCode_returns400() throws Exception {
		String body = """
				{"name":"Pedro","email":"pedro@unispace.test","role":"ESTUDIANTE"}
				""";

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.studentCode").exists());

		verifyNoInteractions(userService);
	}

	@Test
	void create_teacherWithoutStudentCode_returns201() throws Exception {
		String body = """
				{"name":"Mauricio","email":"mauricio@unispace.test","role":"DOCENTE"}
				""";
		when(userService.createUser(any(UserRequest.class))).thenReturn(response(11L));

		mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated());
	}

	@Test
	void update_studentWithoutStudentCode_returns400() throws Exception {
		String body = """
				{"studentCode":"  ","name":"Pedro","email":"pedro@unispace.test","role":"ESTUDIANTE"}
				""";

		mockMvc.perform(put("/api/users/1").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.studentCode").exists());

		verifyNoInteractions(userService);
	}

	@Test
	void getAll_returnsList() throws Exception {
		when(userService.getAllUsers()).thenReturn(List.of(response(1L), response(2L)));

		mockMvc.perform(get("/api/users"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(1));
	}

	@Test
	void getById_notFound_returns404() throws Exception {
		when(userService.getUserById(99L)).thenThrow(new UserNotFoundException(99L));

		mockMvc.perform(get("/api/users/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("User not found with id 99"))
				.andExpect(jsonPath("$.path").value("/api/users/99"));
	}

	@Test
	void getById_nonNumericId_returns400() throws Exception {
		mockMvc.perform(get("/api/users/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));

		verifyNoInteractions(userService);
	}

	@Test
	void delete_existingUser_returns204() throws Exception {
		mockMvc.perform(delete("/api/users/1")).andExpect(status().isNoContent());

		verify(userService).deleteUser(1L);
	}

	@Test
	void delete_userWithBookings_returns409() throws Exception {
		doThrow(new UserInUseException(1L)).when(userService).deleteUser(1L);

		mockMvc.perform(delete("/api/users/1")).andExpect(status().isConflict());
	}

	private UserResponse response(Long id) {
		return new UserResponse(id, "2023100", "Pedro Pérez", "pedro.perez@unispace.test", Role.ESTUDIANTE);
	}

}