package com.microservice.user_service.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import com.microservice.user_service.dto.UserRequest;
import com.microservice.user_service.dto.UserResponse;
import com.microservice.user_service.entity.Role;
import com.microservice.user_service.entity.User;
import com.microservice.user_service.exception.DuplicateUserException;
import com.microservice.user_service.exception.UserInUseException;
import com.microservice.user_service.exception.UserNotFoundException;
import com.microservice.user_service.mapper.UserMapper;
import com.microservice.user_service.repository.UserRepository;
import com.microservice.user_service.service.impl.UserServiceImpl;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

	@Mock
	private UserRepository userRepository;

	private UserServiceImpl userService;

	@BeforeEach
	void setUp() {
		userService = new UserServiceImpl(userRepository, new UserMapper());
	}

	@Test
	void createUser_savesAndReturnsResponse() {
		when(userRepository.existsByEmail("pedro.perez@unispace.test")).thenReturn(false);
		when(userRepository.existsByStudentCode("2023100")).thenReturn(false);
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User user = invocation.getArgument(0);
			ReflectionTestUtils.setField(user, "id", 10L);
			return user;
		});

		UserResponse response = userService.createUser(request());

		assertEquals(10L, response.id());
		assertEquals("Pedro Pérez", response.name());
		assertEquals(Role.ESTUDIANTE, response.role());
	}

	@Test
	void createUser_duplicateEmail_throwsAndDoesNotSave() {
		when(userRepository.existsByEmail("pedro.perez@unispace.test")).thenReturn(true);

		assertThrows(DuplicateUserException.class, () -> userService.createUser(request()));

		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void createUser_duplicateStudentCode_throwsAndDoesNotSave() {
		when(userRepository.existsByEmail("pedro.perez@unispace.test")).thenReturn(false);
		when(userRepository.existsByStudentCode("2023100")).thenReturn(true);

		assertThrows(DuplicateUserException.class, () -> userService.createUser(request()));

		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void getUserById_notFound_throws() {
		when(userRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(UserNotFoundException.class, () -> userService.getUserById(99L));
	}

	@Test
	void updateUser_updatesFields() {
		User existing = existingUser(5L);
		when(userRepository.findById(5L)).thenReturn(Optional.of(existing));
		when(userRepository.existsByEmailAndIdNot("pedro.perez@unispace.test", 5L)).thenReturn(false);
		when(userRepository.existsByStudentCodeAndIdNot("2023100", 5L)).thenReturn(false);
		when(userRepository.save(existing)).thenReturn(existing);

		UserResponse response = userService.updateUser(5L, request());

		assertEquals("Pedro Pérez", response.name());
		assertEquals("pedro.perez@unispace.test", response.email());
	}

	@Test
	void updateUser_emailUsedByAnotherUser_throwsAndDoesNotSave() {
		when(userRepository.findById(5L)).thenReturn(Optional.of(existingUser(5L)));
		when(userRepository.existsByEmailAndIdNot("pedro.perez@unispace.test", 5L)).thenReturn(true);

		assertThrows(DuplicateUserException.class, () -> userService.updateUser(5L, request()));

		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void deleteUser_removesUser() {
		User existing = existingUser(5L);
		when(userRepository.findById(5L)).thenReturn(Optional.of(existing));

		userService.deleteUser(5L);

		verify(userRepository).delete(existing);
		verify(userRepository).flush();
	}

	@Test
	void deleteUser_withBookings_throwsUserInUse() {
		when(userRepository.findById(5L)).thenReturn(Optional.of(existingUser(5L)));
		doThrow(new DataIntegrityViolationException("fk_bookings_users")).when(userRepository).flush();

		assertThrows(UserInUseException.class, () -> userService.deleteUser(5L));
	}

	@Test
	void deleteUser_notFound_throws() {
		when(userRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(UserNotFoundException.class, () -> userService.deleteUser(99L));

		verify(userRepository, never()).delete(any(User.class));
	}

	private UserRequest request() {
		return new UserRequest("2023100", "Pedro Pérez", "pedro.perez@unispace.test", Role.ESTUDIANTE);
	}

	private User existingUser(Long id) {
		User user = new User();
		ReflectionTestUtils.setField(user, "id", id);
		user.setName("Nombre anterior");
		user.setEmail("anterior@unispace.test");
		user.setRole(Role.DOCENTE);
		return user;
	}

}