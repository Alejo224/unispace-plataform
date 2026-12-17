package com.microservice.user_service.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = StudentCodeRequiredValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface StudentCodeRequiredForStudents {

	String message() default "studentCode is required when role is ESTUDIANTE";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
