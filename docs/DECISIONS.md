# DECISIONS

> Descripción
>> Registro de las decisiones arquitectónicas de Unispace (D1 a D8). Cada decisión incluye su estado, motivo, alternativas descartadas y consecuencias. Incluye además las condiciones aprobadas y el registro de pendientes de verificación.

## Objetivo
**Objetivo principal:** Mantener una única fuente de verdad sobre qué se decidió, por qué y qué compromisos técnicos se asumieron, evitando reabrir decisiones ya tomadas.

## Contenido Principal

### 1. Resumen

| Id | Tema | Decisión | Estado |
|---|---|---|---|
| D1 | Base de datos | Una base PostgreSQL con un schema por microservicio y llaves foráneas físicas entre schemas | Aprobada |
| D2 | Autenticación | Sin JWT ni autorización por roles; el rol es un atributo del usuario | Aprobada |
| D3 | Comunicación entre servicios | `RestClient` con balanceo de carga de Spring Cloud | Aprobada |
| D4 | API Gateway | Spring Cloud Gateway con WebFlux | Aprobada |
| D5 | Versión de Java | Java 27 si se verifica entorno e imágenes Docker; si no, Java 25 LTS | Pendiente de verificación |
| D6 | Credenciales | Variables de entorno con valores predeterminados de desarrollo y `.env.example` | Aprobada |
| D7 | Reservas | Se conserva el historial; la devolución actualiza el estado a DEVUELTA | Aprobada |
| D8 | Convenciones de nombres | Código en inglés; columnas de PostgreSQL en español mediante `@Column(name)` | Aprobada |

### 2. Decisiones

#### D1. Estrategia de base de datos

- **Estado:** Aprobada (alternativa B).
- **Contexto:** El requisito académico exige llaves foráneas entre las tablas principales (reservas hacia usuarios y recursos). La buena práctica de microservicios recomienda una base de datos por servicio sin llaves foráneas cruzadas.
- **Decisión:** Una base PostgreSQL (`unispace`) con schemas `users`, `resources` y `bookings`, cada uno propiedad de un microservicio, y llaves foráneas físicas entre schemas cuando corresponde.
- **Motivo:** Es la alternativa que cumple el requisito de llaves foráneas conservando propiedad lógica de datos y sin la complejidad de múltiples instancias.
- **Alternativas descartadas:**
  - Base de datos por servicio sin llaves foráneas cruzadas: no cumple el requisito literal.
  - Base compartida con tablas mezcladas: elimina la propiedad por servicio.
- **Compromiso arquitectónico:** Es un compromiso para cumplir los requisitos académicos y no representa un aislamiento completo de datos.
- **Consecuencias:**
  - Los schemas quedan acoplados por las llaves foráneas; no se puede desplegar ni migrar un servicio de forma totalmente independiente.
  - Hibernate no puede crear esas llaves foráneas: el DDL y los datos iniciales viven en `db/init/` y los servicios usan `ddl-auto=validate`.
  - Los scripts de inicialización solo corren con volumen vacío (`docker compose down -v` para reiniciar).
  - Sin relaciones JPA entre entidades de servicios distintos.
  - Eliminar un usuario o recurso con reservas responde 409 (`ON DELETE RESTRICT`).
- **Referencias:** [[DATABASE]], [[ARCHITECTURE]].

#### D2. Autenticación y autorización

- **Estado:** Aprobada.
- **Decisión:** No se implementa JWT ni autorización basada en roles por ahora. El rol (`ESTUDIANTE`, `DOCENTE`, `ADMIN`) es un atributo del usuario.
- **Motivo:** El plazo es de diez días y el documento de requerimientos no exige autenticación formal; la seguridad no aporta puntaje frente a Docker, CRUD y arquitectura.
- **Consecuencias:**
  - Los endpoints son accesibles sin credenciales; el sistema no es apto para producción en este estado.
  - Agregar seguridad después implicaría incorporar Spring Security y un esquema de tokens, con impacto en el Gateway y en el frontend.
  - Alcance futuro, fuera del plan actual.

#### D3. Comunicación entre servicios

- **Estado:** Aprobada.
- **Decisión:** `RestClient` con balanceo de carga mediante Spring Cloud, direccionando servicios por nombre lógico de Eureka.
- **Motivo:** No requiere dependencias adicionales a las ya necesarias para el balanceo de carga y resulta simple de mantener y probar.
- **Alternativa descartada:** OpenFeign, por añadir una dependencia que no es necesaria.
- **Consecuencias:**
  - La comunicación es síncrona: si un servicio dependiente falla, `booking-service` responde 503.
  - Solo `booking-service` consulta a otros servicios.
  - No se incorpora Circuit Breaker en el alcance actual.

#### D4. API Gateway

- **Estado:** Aprobada.
- **Decisión:** Spring Cloud Gateway con WebFlux, como único punto de entrada, con rutas `lb://` descubiertas vía Eureka.
- **Motivo:** Es la variante más documentada de Spring Cloud Gateway.
- **Consecuencias:**
  - El Gateway es reactivo mientras los demás servicios usan Spring Web (servlet), lo cual es compatible porque el Gateway es un proceso independiente.
  - Debe confirmarse el nombre exacto del starter para Spring Cloud 2026.0.0 (P2).

#### D5. Versión de Java

- **Estado:** Pendiente de verificación. La decisión definitiva depende del entorno local del desarrollador.
- **Situación actual:** `eureka-server/pom.xml` declara `java.version` 27 con Spring Boot 4.2.0 y Spring Cloud 2026.0.0. Spring Boot 4.2 es compatible con Java 17 hasta 27. Java 27 no es versión LTS; Java 25 sí lo es.
- **Criterio de decisión:**
  - Se mantiene Java 27 si `./mvnw test` y `./mvnw spring-boot:run` funcionan en el entorno local y existe una imagen Docker de Java 27 utilizable.
  - En caso contrario se usa Java 25 LTS en todos los servicios.
- **Consecuencias:**
  - Todos los servicios deben usar la misma versión de Java.
  - Si se adopta Java 25, el único cambio sobre código existente es la propiedad `java.version` del pom de Eureka.
  - El resultado de la verificación se registrará aquí al cerrarse (Día 0 del [[DEVELOPMENT_PLAN]]).

#### D6. Gestión de credenciales y configuración

- **Estado:** Aprobada.
- **Decisión:** Toda la configuración sensible se define con variables de entorno con valores predeterminados de desarrollo en el `docker-compose.yml` (`${VARIABLE:-valor}`), más un archivo `.env.example` versionado. El `.env` real permanece fuera del control de versiones.
- **Motivo:** Cumple a la vez que el sistema arranque desde un clon limpio sin configuración manual y que no se versionen contraseñas reales.
- **Consecuencias:**
  - Los valores predeterminados son exclusivamente de desarrollo y deben sobrescribirse en cualquier entorno distinto.
  - Los nombres de variables se definen en la etapa de infraestructura.

#### D7. Ciclo de vida de las reservas

- **Estado:** Aprobada.
- **Decisión:** Estados `RESERVADA`, `EN_PRESTAMO`, `DEVUELTA` y `CANCELADA`, sin flujo de aprobación. Se conserva el historial: una devolución actualiza el estado a `DEVUELTA` y registra `fecha_devolucion`, sin eliminar la reserva.
- **Motivo:** El historial es necesario para trazabilidad y para asociar incidentes; mantiene el modelo simple.
- **Consecuencias:**
  - La columna `fecha_devolucion` se agrega a `bookings`.
  - Eliminar usuarios, recursos o reservas con datos asociados responde 409.
  - La disponibilidad se calcula con las reservas en estado RESERVADA y EN_PRESTAMO.
  - Pendientes: mecanismo de cancelación y semántica de `DELETE` sobre reservas (P6).

#### D8. Convenciones de nombres

- **Estado:** Aprobada.
- **Decisión:** Clases, métodos, variables, DTO y endpoints en inglés siguiendo las convenciones de Java. Las columnas de PostgreSQL conservan los nombres en español mediante `@Column(name = "...")`, para mantener correspondencia con los requerimientos académicos.
- **Consecuencias:**
  - Existe una tabla de correspondencia entre campos Java y columnas (ver [[DATABASE]]).
  - Los nombres de columnas de llave foránea siguen el documento de requerimientos: `fk_user_id`, `fk_resource_id`, `fk_booking_id`.
  - Las constantes de las enumeraciones no están definidas aún (P12).

### 3. Condiciones adicionales aprobadas

- CRUD completo para `users`, `resources` y `bookings`.
- `incidents` con creación, consulta y listado únicamente.
- Sin relaciones JPA entre entidades de microservicios distintos.
- Sin tecnologías adicionales que no sean necesarias.
- Código sencillo y profesional.

### 4. Aspectos de la arquitectura general aprobados

- Componentes: `eureka-server`, `api-gateway`, `user-service`, `resource-service`, `booking-service` y PostgreSQL.
- Se reutiliza el `eureka-server` existente; solo se completan Dockerfile e integración con Docker Compose.
- Monorepo con proyectos Maven independientes, sin POM padre.
- `resource-service` es dueño del estado permanente del recurso; `booking-service` calcula la disponibilidad por franja horaria.
- Backend primero; frontend después de que las APIs funcionen.

### 5. Registro de pendientes de verificación

| Id | Pendiente | Relacionado | Cuándo se resuelve |
|---|---|---|---|
| P1 | Verificar entorno local (`java -version`, `./mvnw test`, `./mvnw spring-boot:run`) y disponibilidad de imagen Docker de Java | D5 | Día 0 |
| P2 | Nombre del starter de Spring Cloud Gateway WebFlux para el train 2026.0.0 | D4 | Día 2, antes del pom |
| P3 | Versión de springdoc-openapi compatible con Spring Boot 4.2 | Documentación de API | Día 3, antes del pom |
| P4 | Compatibilidad de Lombok con la versión de Java definitiva | D5 | Día 3, antes del pom |
| P5 | Comando de healthcheck por contenedor (disponibilidad de `curl` o `wget` en la imagen base) | D6 | Día 1 |
| P6 | Mecanismo de cancelación de reservas y semántica de `DELETE /api/bookings/{id}` frente a la conservación del historial | D7 | Día 5 |
| P7 | Códigos HTTP cuando el usuario o recurso referenciado no existe | D3 | Día 5 |
| P8 | Tecnología del frontend (Thymeleaf o React, Vue, Angular) | | Día 7 |
| P9 | Tipo de dato de fechas (`TIMESTAMP` o `TIMESTAMPTZ`) | D1 | Día 1 |
| P10 | Usuarios de base de datos por servicio (refuerzo opcional, no aprobado) | D1 | Si sobra tiempo |
| P11 | Constraint de exclusión para impedir solapamientos de forma atómica (opcional, no aprobado) | D7 | Si sobra tiempo |
| P12 | Idioma de las constantes de enumeraciones: se propone usar los mismos valores almacenados (`RESERVADA`, `EN_PRESTAMO`, `DEVUELTA`, `ESTUDIANTE`, etc.) para evitar conversores, lo que excepciona D8 para estas constantes | D8 | Antes del Día 3 |
| P13 | Ajustes opcionales de Eureka en contenedores: `prefer-ip-address` y autopreservación en desarrollo | D6 | Día 1 y Día 2 |

### 6. Registro de cambios

| Fecha | Cambio |
|---|---|
| 2026-12-06 | Creación del registro. D1, D2, D3, D4, D6, D7 y D8 aprobadas; D5 pendiente de verificación |

## Véase También
- [[ARCHITECTURE]]
- [[DATABASE]]
- [[DEVELOPMENT_PLAN]]

**Última modificación:** 2026-12-06
