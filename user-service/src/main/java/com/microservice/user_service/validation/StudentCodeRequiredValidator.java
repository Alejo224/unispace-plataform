package com.microservice.user_service.validation;

import com.microservice.user_service.dto.UserRequest;
import com.microservice.user_service.entity.Role;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class StudentCodeRequiredValidator
		implements ConstraintValidator<StudentCodeRequiredForStudents, UserRequest> {

	@Override
	public boolean isValid(UserRequest request, ConstraintValidatorContext context) {
		if (request.role() != Role.ESTUDIANTE || request.studentCode() != null) {
			return true;
		}
		context.disableDefaultConstraintViolation();
		context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
				.addPropertyNode("studentCode")
				.addConstraintViolation();
		return false;
	}

}
