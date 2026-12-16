package com.microservice.user_service.service.impl;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microservice.user_service.dto.UserRequest;
import com.microservice.user_service.dto.UserResponse;
import com.microservice.user_service.entity.User;
import com.microservice.user_service.exception.DuplicateUserException;
import com.microservice.user_service.exception.UserInUseException;
import com.microservice.user_service.exception.UserNotFoundException;
import com.microservice.user_service.mapper.UserMapper;
import com.microservice.user_service.repository.UserRepository;
import com.microservice.user_service.service.UserService;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

	private final UserRepository userRepository;
	private final UserMapper userMapper;

	public UserServiceImpl(UserRepository userRepository, UserMapper userMapper) {
		this.userRepository = userRepository;
		this.userMapper = userMapper;
	}

	@Override
	@Transactional
	public UserResponse createUser(UserRequest request) {
		if (userRepository.existsByEmail(request.email())) {
			throw new DuplicateUserException("email", request.email());
		}
		if (request.studentCode() != null && userRepository.existsByStudentCode(request.studentCode())) {
			throw new DuplicateUserException("studentCode", request.studentCode());
		}
		User saved = userRepository.save(userMapper.toEntity(request));
		return userMapper.toResponse(saved);
	}

	@Override
	public List<UserResponse> getAllUsers() {
		return userRepository.findAll(Sort.by("id")).stream()
				.map(userMapper::toResponse)
				.toList();
	}

	@Override
	public UserResponse getUserById(Long id) {
		return userMapper.toResponse(findUser(id));
	}

	@Override
	@Transactional
	public UserResponse updateUser(Long id, UserRequest request) {
		User user = findUser(id);
		if (userRepository.existsByEmailAndIdNot(request.email(), id)) {
			throw new DuplicateUserException("email", request.email());
		}
		if (request.studentCode() != null && userRepository.existsByStudentCodeAndIdNot(request.studentCode(), id)) {
			throw new DuplicateUserException("studentCode", request.studentCode());
		}
		userMapper.updateEntity(user, request);
		return userMapper.toResponse(userRepository.save(user));
	}

	@Override
	@Transactional
	public void deleteUser(Long id) {
		User user = findUser(id);
		try {
			userRepository.delete(user);
			userRepository.flush();
		} catch (DataIntegrityViolationException ex) {
			throw new UserInUseException("Usuario en uso id: " + id);
		}
	}

	private User findUser(Long id) {
		return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("Usuario no encontrado id: " + id));
	}

}
