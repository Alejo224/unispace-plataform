package com.microservice.user_service.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "users", schema = "users")
@Getter
@Setter
public class User {

    @Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "codigo_estudiante", length = 20)
	private String studentCode;

	@Column(name = "nombre", nullable = false, length = 100)
	private String name;

	@Column(name = "correo", nullable = false, length = 150)
	private String email;

	@Enumerated(EnumType.STRING)
	@Column(name = "rol", nullable = false, length = 20)
	private Role role;
}
