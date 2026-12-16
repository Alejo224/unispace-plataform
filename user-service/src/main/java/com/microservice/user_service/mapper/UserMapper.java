package com.microservice.user_service.mapper;

import com.microservice.user_service.dto.UserRequest;
import com.microservice.user_service.dto.UserResponse;
import com.microservice.user_service.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toEntity(UserRequest request) {
        if (request == null) {
            return null;
        }

        User user = new User();
        updateEntity(user, request);
        return user;
    }

    public void updateEntity(User user, UserRequest request) {
        if (user == null || request == null) {
            return;
        }
        user.setStudentCode(request.studentCode());
        user.setName(request.name());
        user.setEmail(request.email());
        user.setRole(request.role());
    }

    public UserResponse toResponse(User user) {
        if (user == null) {
            return null;
        }
        return new UserResponse(
                user.getId(),
                user.getStudentCode(),
                user.getName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
