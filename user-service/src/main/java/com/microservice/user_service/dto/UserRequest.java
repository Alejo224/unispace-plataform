package com.microservice.user_service.dto;

import com.microservice.user_service.entity.Role;
import com.microservice.user_service.validation.StudentCodeRequiredForStudents;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@StudentCodeRequiredForStudents
public record UserRequest(
		@Size(max = 20) String studentCode,
		@NotBlank @Size(max = 100) String name,
		@NotBlank @Email @Size(max = 150) String email,
		@NotNull Role role) {

	public UserRequest {
		studentCode = studentCode == null || studentCode.isBlank() ? null : studentCode.trim();
		name = name == null ? null : name.trim();
		email = email == null ? null : email.trim();
	}

}