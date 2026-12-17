package com.microservice.user_service.dto;

import com.microservice.user_service.entity.Role;

public record UserResponse(
        Long id,
        String studenCode,
        String name,
        String email,
        Role role
) {
}
