# ARCHITECTURE

> Descripción
>> Arquitectura de Unispace, plataforma web para la gestión de reservas de espacios y equipos universitarios. Describe los componentes, las responsabilidades de cada microservicio, la comunicación entre servicios, el descubrimiento de servicios, el API Gateway y la estrategia de persistencia.

## Objetivo
**Objetivo principal:** Establecer la referencia arquitectónica del proyecto antes de la implementación, de modo que cada servicio se construya con límites, contratos y convenciones consistentes.

## Contenido Principal

### 1. Alcance y restricciones

| Aspecto | Definición |
|---|---|
| Alcance actual | Backend completo (API REST). El frontend se desarrolla después de que las APIs funcionen |
| Plazo | Aproximadamente 10 días (ver [[DEVELOPMENT_PLAN]]) |
| Despliegue | Todo el sistema se inicia con `docker compose up --build`, sin configuración manual adicional |
| Autenticación | No se implementa JWT ni autorización por roles (D2) |
| Idioma del código | Clases, métodos, variables, DTO y endpoints en inglés (D8) |

Las decisiones referenciadas (D1 a D8) están registradas en [[DECISIONS]].

### 2. Vista general

```mermaid
flowchart LR
    Client[Cliente / Frontend] --> GW[api-gateway :8080]

    GW -->|/api/users| US[user-service :8081]
    GW -->|/api/resources| RS[resource-service :8082]
    GW -->|/api/bookings, /api/incidents| BS[booking-service :8083]

    BS -->|REST| US
    BS -->|REST| RS

    GW -.registro y descubrimiento.-> EU[eureka-server :8761]
    US -.-> EU
    RS -.-> EU
    BS -.-> EU

    US --> DB[(PostgreSQL<br/>base unispace)]
    RS --> DB
    BS --> DB
```

| Componente | Puerto interno | Publicado al host | Tecnología |
|---|---|---|---|
| eureka-server | 8761 | Sí (inspección en desarrollo) | Spring Cloud Netflix Eureka Server |
| api-gateway | 8080 | Sí (único punto de entrada de clientes) | Spring Cloud Gateway (WebFlux) |
| user-service | 8081 | No | Spring Boot, Spring Web, Spring Data JPA |
| resource-service | 8082 | No | Spring Boot, Spring Web, Spring Data JPA |
| booking-service | 8083 | No | Spring Boot, Spring Web, Spring Data JPA |
| postgres | 5432 | No | PostgreSQL |

Plataforma base (existente en `eureka-server/pom.xml`): Spring Boot 4.2.0, Spring Cloud 2026.0.0, Maven. La versión de Java está sujeta a la decisión D5 (pendiente de verificación).

### 3. Responsabilidades de los microservicios

Cada servicio es un proyecto Maven independiente, con su propio Dockerfile, y organiza su código en `controller`, `service`, `service/impl`, `repository`, `entity`, `dto`, `mapper`, `exception` y `config`.

#### 3.1 user-service

- Registro, consulta, actualización y eliminación de usuarios (estudiantes, docentes, administradores).
- Administración del rol como atributo del usuario.
- Propietario del schema `users`.
- No depende de otros servicios.

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/users` | Crear usuario |
| GET | `/api/users` | Listar usuarios |
| GET | `/api/users/{id}` | Consultar usuario |
| PUT | `/api/users/{id}` | Actualizar usuario |
| DELETE | `/api/users/{id}` | Eliminar usuario (409 si tiene reservas) |

#### 3.2 resource-service

- Administración de espacios y equipos, clasificados por categoría.
- Mantiene el estado permanente del recurso (disponible, en mantenimiento, fuera de servicio).
- Propietario del schema `resources`.
- No depende de otros servicios.

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/resources` | Crear recurso |
| GET | `/api/resources` | Listar recursos, con filtros opcionales `category` y `status` |
| GET | `/api/resources/{id}` | Consultar recurso |
| PUT | `/api/resources/{id}` | Actualizar recurso |
| DELETE | `/api/resources/{id}` | Eliminar recurso (409 si tiene reservas) |

#### 3.3 booking-service

- Gestión de reservas, préstamos (recogida) y devoluciones.
- Control de fechas y detección de solapamiento de reservas por recurso.
- Cálculo de disponibilidad por franja horaria.
- Registro de incidentes asociados a una reserva.
- Propietario del schema `bookings`.
- Depende de `user-service` y `resource-service` (consulta síncrona).

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/bookings` | Crear reserva (estado inicial RESERVADA) |
| GET | `/api/bookings` | Listar reservas |
| GET | `/api/bookings/{id}` | Consultar reserva |
| PUT | `/api/bookings/{id}` | Actualizar reserva |
| DELETE | `/api/bookings/{id}` | Cancelar reserva (baja lógica: RESERVADA a CANCELADA; no elimina filas) |
| PATCH | `/api/bookings/{id}/pickup` | Registrar recogida (RESERVADA a EN_PRESTAMO) |
| PATCH | `/api/bookings/{id}/return` | Registrar devolución (EN_PRESTAMO a DEVUELTA) |
| GET | `/api/bookings/availability` | Consultar disponibilidad (`resourceId`, `from`, `to`) |
| POST | `/api/incidents` | Crear incidente |
| GET | `/api/incidents` | Listar incidentes |
| GET | `/api/incidents/{id}` | Consultar incidente |

Incidentes: solo creación, consulta y listado (condición aprobada).

**Cumplimiento del CRUD en reservas.** El historial de reservas se conserva, por lo que ninguna operación de la API elimina filas de `bookings`. El CRUD se satisface así:

| Operación | Endpoint | Comportamiento |
|---|---|---|
| Create | `POST /api/bookings` | Crea la reserva en estado RESERVADA |
| Read | `GET /api/bookings`, `GET /api/bookings/{id}` | Listado y consulta, incluyendo reservas DEVUELTA y CANCELADA |
| Update | `PUT /api/bookings/{id}` y `PATCH` de `pickup` y `return` | Los cambios de estado se realizan únicamente mediante `pickup`, `return` y `DELETE` |
| Delete | `DELETE /api/bookings/{id}` | Baja lógica: cambia el estado a CANCELADA y conserva el registro. Solo es válida desde RESERVADA; desde otros estados responde 409 |

Los campos modificables mediante `PUT` y sus condiciones se definen al implementar `booking-service`.

#### 3.4 Reparto de responsabilidad sobre disponibilidad

- `resource-service` es el único que escribe el estado permanente del recurso.
- `booking-service` calcula la disponibilidad por franja horaria a partir de las reservas activas (RESERVADA y EN_PRESTAMO) que se solapan.
- Ningún servicio actualiza datos de otro, lo que evita escrituras duplicadas sobre el mismo dato.

### 4. Comunicación entre servicios

#### 4.1 Externa

El cliente solo conoce el API Gateway. Los servicios de dominio no se publican al host.

#### 4.2 Interna

- Comunicación síncrona REST entre servicios, usando `RestClient` con balanceo de carga de Spring Cloud (D3). Los servicios se direccionan por nombre lógico registrado en Eureka, no por `localhost` ni por IP.
- El único flujo entre servicios es `booking-service` hacia `user-service` y `resource-service`. Estos dos últimos no se llaman entre sí ni llaman a `booking-service`.

```mermaid
sequenceDiagram
    participant C as Cliente
    participant G as api-gateway
    participant B as booking-service
    participant U as user-service
    participant R as resource-service
    participant D as PostgreSQL

    C->>G: POST /api/bookings
    G->>B: Enrutar (lb://booking-service)
    B->>B: Validar DTO
    B->>U: GET /api/users/{id}
    U-->>B: Usuario
    B->>R: GET /api/resources/{id}
    R-->>B: Recurso (estado)
    B->>D: Verificar solapamiento
    B->>D: Insertar reserva (RESERVADA)
    B-->>G: 201 Created
    G-->>C: 201 Created
```

#### 4.3 Ciclo de vida de una reserva

```mermaid
stateDiagram-v2
    [*] --> RESERVADA
    RESERVADA --> EN_PRESTAMO: pickup
    EN_PRESTAMO --> DEVUELTA: return
    RESERVADA --> CANCELADA: DELETE (cancelación)
    DEVUELTA --> [*]
    CANCELADA --> [*]
```

La devolución no elimina la reserva: actualiza su estado a DEVUELTA y registra la fecha de devolución, conservando el historial (D7). La cancelación es un cambio de estado a CANCELADA expuesto mediante `DELETE`, sin eliminación física.

#### 4.4 Manejo de errores de comunicación

- Si un servicio dependiente no responde, `booking-service` traduce el fallo a una respuesta 503 con un mensaje descriptivo.
- El API Gateway responde con el cuerpo JSON de errores de Spring Boot (estado, mensaje y ruta), sin código propio. Un servicio sin instancias registradas produce 503; los tiempos de espera de conexión (2 s) y de respuesta (10 s) producen 504. Un cliente que solicita explícitamente `text/html`, como un navegador, recibe la página de error HTML.
- No se incorpora Circuit Breaker en el alcance actual.
- Cada servicio centraliza sus excepciones de dominio en un manejador global (`@RestControllerAdvice`) y valida las entradas con Jakarta Validation.

### 5. Service Discovery

- Se reutiliza el `eureka-server` existente sin reconstruirlo. Su configuración actual (puerto 8761, `register-with-eureka: false`, `fetch-registry: false`) es la correcta para un servidor standalone.
- Cada cliente se registra con su `spring.application.name`: `api-gateway`, `user-service`, `resource-service`, `booking-service`.
- Dentro de contenedores, la dirección de Eureka se inyecta mediante variable de entorno apuntando al nombre del servicio Docker (`eureka-server`), nunca a `localhost`.
- Cambios previstos sobre el componente existente: Dockerfile y entrada en `docker-compose.yml`. El endpoint `/actuator/health` ya está disponible por la dependencia `actuator`.
- Los clientes de Eureka se registran por IP (`eureka.instance.prefer-ip-address=true`), de modo que la resolución no dependa del nombre de host del contenedor. La autopreservación de Eureka permanece en su valor predeterminado.

### 6. API Gateway

- Tecnología: Spring Cloud Gateway con WebFlux (D4). Los demás servicios usan Spring Web, como exige el documento de requerimientos.
- Único punto de entrada para el frontend.
- Descubre los destinos mediante Eureka y los enruta con el esquema `lb://<service-name>`.
- Sin autenticación ni autorización en esta fase (D2).

| Prefijo de ruta | Destino |
|---|---|
| `/api/users/**` | `lb://user-service` |
| `/api/resources/**` | `lb://resource-service` |
| `/api/bookings/**` | `lb://booking-service` |
| `/api/incidents/**` | `lb://booking-service` |

Starter: `spring-cloud-starter-gateway-server-webflux` (Spring Cloud Gateway 5.1.0). Las propiedades usan el prefijo `spring.cloud.gateway.server.webflux`; el prefijo anterior ya no se soporta desde Spring Cloud 2026.0.0. Las rutas no eliminan el prefijo: los servicios exponen `/api/...` directamente. `booking-service` atiende dos prefijos (`/api/bookings/**` y `/api/incidents/**`) mediante una única ruta.

### 7. Estrategia de persistencia

- Una única instancia de PostgreSQL con una base de datos `unispace` y un schema por microservicio: `users`, `resources`, `bookings` (D1).
- Cada servicio es propietario de su schema y es el único que escribe en él.
- Existen llaves foráneas físicas entre schemas (de `bookings` hacia `users` y `resources`).
- En JPA no existen relaciones (`@ManyToOne`, `@OneToMany`) entre entidades de servicios distintos. Las referencias entre servicios son columnas `Long` simples, validadas mediante llamadas REST.
- El DDL, las llaves foráneas y los datos iniciales se definen en scripts SQL ejecutados por la imagen de PostgreSQL en el primer arranque. Los servicios usan `spring.jpa.hibernate.ddl-auto=validate`, porque Hibernate no puede crear las llaves foráneas entre schemas.
- Los datos persisten en un volumen Docker. Los scripts de inicialización solo se ejecutan con volumen vacío; para reiniciar los datos se usa `docker compose down -v`.

**Compromiso arquitectónico.** Esta estrategia existe para cumplir el requisito académico de llaves foráneas entre las tablas principales. No representa un aislamiento completo de datos: las llaves foráneas físicas acoplan los schemas, por lo que un servicio no puede migrarse o desplegarse de forma totalmente independiente de los otros. La separación entre servicios es lógica (propiedad por schema y ausencia de relaciones JPA), no física.

El modelo detallado se encuentra en [[DATABASE]].

### 8. Despliegue y configuración

- Un `Dockerfile` por microservicio y un `docker-compose.yml` en la raíz del repositorio.
- Red interna de Docker; los contenedores se comunican por nombre de servicio.
- Orden de arranque garantizado con healthchecks y `depends_on` con condición `service_healthy`: los servicios de dominio dependen de PostgreSQL y de Eureka saludables; el Gateway depende de Eureka. Eureka no depende de PostgreSQL.
- Configuración mediante variables de entorno con valores predeterminados de desarrollo (`${VARIABLE:-valor}`) y un archivo `.env.example` versionado (D6). El archivo `.env` real permanece fuera del control de versiones.
- Límites de memoria de la JVM por contenedor, dado que se ejecutan cinco aplicaciones Spring Boot y PostgreSQL en una misma máquina.

### 9. Estructura del repositorio

```
unispace-plataform/
  docker-compose.yml
  .env.example
  README.md
  db/init/
  docs/
  eureka-server/
  api-gateway/
  user-service/
  resource-service/
  booking-service/
```

- Proyectos Maven independientes, sin POM padre. Cada servicio se construye de forma autónoma y su Dockerfile usa su propia carpeta como contexto.
- Paquete base: `com.microservice.<nombre_servicio>`, consistente con `com.microservice.eureka_server`.
- Los mappers entre entidad y DTO son clases simples; no se incorporan librerías de mapeo adicionales.

### 10. Pendientes de verificación

| Id | Pendiente |
|---|---|
| P1 | Versión de Java (D5): 27 o 25 LTS, según verificación local e imágenes Docker |
| P3 | Versión de springdoc-openapi compatible con Spring Boot 4.2 |
| P4 | Compatibilidad de Lombok con la versión de Java definitiva |
| P5 | Comando de healthcheck por contenedor (disponibilidad de `curl` o `wget` en la imagen) |
| P7 | Códigos HTTP exactos cuando el usuario o recurso referenciado no existe |
| P8 | Tecnología del frontend (se decide en el día 7) |

La lista completa y su seguimiento, incluidos los pendientes ya cerrados, están en [[DECISIONS]].

## Véase También
- [[DATABASE]]
- [[DEVELOPMENT_PLAN]]
- [[DECISIONS]]

**Última modificación:** 2026-12-06