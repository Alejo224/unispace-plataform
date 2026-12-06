---
fileClass: NotaBase, NotaBase-mejorado
id:
tipo:
aliases:
tags:
  - Dev/Coding/Java
  - Dev/Backend
  - Dev/Backend/Spring-Boot
  - Dev
  - Dev/Coding
fecha_creacion: 2026-11-30
fecha_actualizacion:
autor: Alejandro
estado: En progreso
categoria:
  - SoftwareDeveloper
referencias:
enlace_directo:
source:
---
# Contexto general

Cada estudiante o grupo deberá diseñar, desarrollar y documentar una
aplicación web basada en Spring Boot (Java) bajo arquitectura de
microservicios, utilizando Docker para la contenedorización del proyecto
y consultas persistentes con JPA y relaciones entre entidades.
La temática es de libre elección, siempre que cumpla el nivel mínimo de
complejidad exigido.

## 2. Requerimientos mínimos técnicos

### Arquitectura y patrones
• Arquitectura microservicios
• Patrón API Gateway
• Patrón Service Discovery (opcional)
• Patrón DTO + Services + Repository
### Tecnologías obligatorias
• Java + Spring Boot
• Spring Web
• Spring Data JPA
• Base de datos (MySQL o PostgreSQL)
• Thymeleaf o React/Vue/Angular (libre elección)
• Docker
• Git (repositorio en GitHub obligatorio)

## Microservicios obligatorios (mínimo 3)
Cada microservicio debe ejecutar en contenedor separado, ejemplo:
✔ Servicio principal (dominio)
✔ Servicio de usuarios/autenticación

✔ Servicio relacionado con una entidad secundaria (inventario, reservas,
pedidos, recursos, etc.)

## Estructura mínima de base de datos (obligatoria)

Cada proyecto deberá tener mínimo 4 tablas, dos con llaves foráneas:
• Tabla A (principal)
• Tabla B (principal)
• Tabla C (relación o dominio con FK a A y B)
• Tabla D (entidad opcional con FK a A o B)

## Entregables del software

#Dev/Backend 
• API REST 100% funcional
• CRUD completo en al menos 3 de las 4 entidades

#Dev/Frontend 
• Listado
• Formulario de registro
• Menú de navegación

#Infra/Docker 

• Archivo `Dockerfile` para cada microservicio
• archivo `docker-compose.yml` ejecutando todo el sistema
se debe poder ejecutar todo con docker-compose up
base de datos

• `Script.sql` con datos iniciales o
• `data.sql` inserciones automáticas

## Documento para entregar

1. Descripción del problema
Planteamiento del contexto, usuario final, necesidad que resuelve.
2. Objetivo general de la aplicación
Ejemplo: “Desarrollar una aplicación web basada en microservicios que permita gestionar ___
con persistencia de datos y despliegue mediante Docker.”
3. Objetivos específicos
• Diseñar la estructura de base de datos...
• Implementar un API REST...
• Integrar microservicios con patrón ___...

• Contenerizar los servicios con Docker y orquestarlos con docker-
compose.

4. Justificación de la aplicación
Explicar:
• ¿Por qué se eligió esa temática?
• ¿Qué problema real resuelve?
• ¿Quién lo usaría?
5. Patrón de microservicio utilizado

**Opciones sugeridas:**
• API Gateway
• Service Registry (Eureka)
• Circuit Breaker (Resilience4j)
• CQRS (si quieren subir nota)
• Event-Driven con RabbitMQ (opcional)
6. Arquitectura general
Incluye diagrama simple:
• Microservicio A, B, C
• Base de datos
• Gateway
• Comunicación

7. Conclusiones finales del proyecto
• Dificultades
• Aprendizajes
• Recomendaciones
Criterios de evaluación (5.0)

Criterio Puntaje
Diseño de entidades y relaciones JPA 1.0
Implementación de API REST + CRUD 1.0
Arquitectura en microservicios 1.0
Implementación de Docker y docker-compose 1.0
Documento PDF bien estructurado y entregables completos 1.0
TOTAL 5.0

Condiciones de entrega
✔ Entregar por Moodle / GitHub
✔ Obligatorio subir:

• Repositorio con código
• docker-compose.yml funcionando
• PDF del documento
• Capturas del sistema funcionando

# Plataforma de Reservas de Espacios y Equipos Universitarios

Un problema real y fácil de justificar en el documento PDF (préstamo de laboratorios, salas de estudio o proyectores en la sede).

- **Microservicios (3 + Gateway):**
    
    - `api-gateway`: Punto único de entrada.
        
    - `user-service`: Gestión de estudiantes, docentes y roles.
        
    - `resource-service`: Catálogo de espacios y equipos disponibles.
        
    - `booking-service`: Control de horarios, préstamos y devoluciones.
        
- **Estructura de Base de Datos (4 tablas):**
    
    - **Tabla A (`users`):** id, codigo_estudiante, nombre, correo.
        
    - **Tabla B (`resources`):** id, nombre_recurso, categoria, estado.
        
    - **Tabla C (`bookings`):** id, fecha_inicio, fecha_fin, estado, fk_user_id, fk_resource_id.
        
    - **Tabla D (`incidents`):** id, descripcion_dano, fecha_reporte, fk_booking_id.