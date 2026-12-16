package com.microservice.user_service.repository;

import com.microservice.user_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);
    boolean existsByStudentCode(String studenCode);

    // Útiles al actualizar (PUT) para verificar si el correo o código ya pertenece a otro id
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByStudentCodeAndIdNot(String studentCode, Long id);
}
