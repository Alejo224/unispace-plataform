# DATABASE

> Descripción
>> Modelo de datos de Unispace en PostgreSQL. Define los schemas y su propietario, las cuatro tablas, sus columnas y tipos, llaves primarias y foráneas, restricciones y la correspondencia con las entidades JPA.

## Objetivo
**Objetivo principal:** Especificar el modelo relacional que se implementará en los scripts de inicialización y que las entidades JPA deben respetar, dejando explícito el compromiso arquitectónico asociado a las llaves foráneas entre schemas.

## Contenido Principal

### 1. Compromiso arquitectónico (D1)

La arquitectura de microservicios recomienda que cada servicio sea dueño exclusivo de sus datos. El requisito académico exige, en cambio, una tabla de reservas con llaves foráneas hacia usuarios y recursos. Para cumplir ambos objetivos se adopta:

- Una única instancia de PostgreSQL con una base de datos `unispace`.
- Un schema por microservicio (`users`, `resources`, `bookings`).
- Llaves foráneas físicas entre schemas cuando corresponde.
- Ninguna relación JPA entre entidades de microservicios distintos.

**Este diseño no representa un aislamiento completo de datos.** Las llaves foráneas físicas acoplan los schemas a nivel de base de datos. Consecuencias:

- Un servicio no puede migrar ni desplegar su schema de forma totalmente independiente.
- El orden de creación de schemas y tablas importa: `users` y `resources` deben existir antes que `bookings`.
- Los cambios en las tablas referenciadas (`users.users`, `resources.resources`) pueden afectar a `booking-service`.
- La separación entre servicios es lógica (propiedad por schema y ausencia de relaciones JPA), no física.

### 2. Schemas y propiedad

| Schema | Tabla | Servicio propietario | Escribe | Lee directamente |
|---|---|---|---|---|
| `users` | `users` | user-service | user-service | user-service |
| `resources` | `resources` | resource-service | resource-service | resource-service |
| `bookings` | `bookings` | booking-service | booking-service | booking-service |
| `bookings` | `incidents` | booking-service | booking-service | booking-service |

Reglas:

- Cada servicio solo ejecuta consultas sobre su propio schema desde JPA.
- `booking-service` no lee `users` ni `resources` directamente: obtiene esos datos por REST (ver [[ARCHITECTURE]]). La única conexión entre schemas son las llaves foráneas, que actúan como garantía de integridad.
- Las entidades `Incident` y `Booking` comparten schema, por lo que su relación es una llave foránea ordinaria y puede mapearse según se decida en la implementación.

### 3. Modelo entidad-relación

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : "fk_user_id"
    RESOURCES ||--o{ BOOKINGS : "fk_resource_id"
    BOOKINGS ||--o{ INCIDENTS : "fk_booking_id"

    USERS {
        bigint id PK
        varchar codigo_estudiante UK
        varchar nombre
        varchar correo UK
        varchar rol
    }
    RESOURCES {
        bigint id PK
        varchar nombre_recurso
        varchar categoria
        varchar estado
    }
    BOOKINGS {
        bigint id PK
        timestamp fecha_inicio
        timestamp fecha_fin
        timestamp fecha_devolucion
        varchar estado
        bigint fk_user_id FK
        bigint fk_resource_id FK
    }
    INCIDENTS {
        bigint id PK
        text descripcion_dano
        timestamp fecha_reporte
        bigint fk_booking_id FK
    }
```

Cumplimiento del requisito académico: cuatro tablas, de las cuales dos tienen llaves foráneas (`bookings` con dos y `incidents` con una).

Nota: el documento de requerimientos pide que la tabla D tenga llave foránea a A o B; `incidents` referencia a `bookings` (tabla C). Es una desviación menor del texto literal, aceptada en el análisis inicial.

### 4. Descripción de las tablas

#### 4.1 `users.users`

Estudiantes, docentes y administradores. El rol es un atributo; no se implementa autorización basada en roles (D2).

| Columna | Tipo | Nulo | Restricciones |
|---|---|---|---|
| `id` | BIGINT | No | PK, generado como identidad |
| `codigo_estudiante` | VARCHAR(20) | Sí | UNIQUE. Opcional porque los docentes no tienen código de estudiante |
| `nombre` | VARCHAR(100) | No | |
| `correo` | VARCHAR(150) | No | UNIQUE |
| `rol` | VARCHAR(20) | No | CHECK en (`ESTUDIANTE`, `DOCENTE`, `ADMIN`) |

#### 4.2 `resources.resources`

Espacios (laboratorios, salas) y equipos prestables.

| Columna | Tipo | Nulo | Restricciones |
|---|---|---|---|
| `id` | BIGINT | No | PK, generado como identidad |
| `nombre_recurso` | VARCHAR(120) | No | |
| `categoria` | VARCHAR(30) | No | CHECK en (`LABORATORIO`, `SALA_ESTUDIO`, `EQUIPO`) |
| `estado` | VARCHAR(30) | No | CHECK en (`DISPONIBLE`, `EN_MANTENIMIENTO`, `FUERA_DE_SERVICIO`); valor por defecto `DISPONIBLE` |

El estado de esta tabla es permanente (condición del recurso). La disponibilidad por franja horaria no se almacena: se calcula a partir de las reservas.

#### 4.3 `bookings.bookings`

Reservas y préstamos. Conserva el historial: ninguna transición de estado elimina filas (D7).

| Columna | Tipo | Nulo | Restricciones |
|---|---|---|---|
| `id` | BIGINT | No | PK, generado como identidad |
| `fecha_inicio` | TIMESTAMP | No | |
| `fecha_fin` | TIMESTAMP | No | CHECK `fecha_fin > fecha_inicio` |
| `fecha_devolucion` | TIMESTAMP | Sí | Nula hasta que se registra la devolución |
| `estado` | VARCHAR(20) | No | CHECK en (`RESERVADA`, `EN_PRESTAMO`, `DEVUELTA`, `CANCELADA`); valor por defecto `RESERVADA` |
| `fk_user_id` | BIGINT | No | FK a `users.users(id)`, ON DELETE RESTRICT |
| `fk_resource_id` | BIGINT | No | FK a `resources.resources(id)`, ON DELETE RESTRICT |

Columnas añadidas respecto al documento de requerimientos: `fecha_devolucion` (necesaria para registrar devoluciones sin eliminar la reserva).

#### 4.4 `bookings.incidents`

Daños reportados sobre una reserva.

| Columna | Tipo | Nulo | Restricciones |
|---|---|---|---|
| `id` | BIGINT | No | PK, generado como identidad |
| `descripcion_dano` | TEXT | No | |
| `fecha_reporte` | TIMESTAMP | No | Valor por defecto: fecha y hora actuales |
| `fk_booking_id` | BIGINT | No | FK a `bookings.bookings(id)`, ON DELETE RESTRICT |

### 5. Llaves primarias y foráneas

| Origen | Columna | Destino | Entre schemas | Al eliminar |
|---|---|---|---|---|
| `bookings.bookings` | `fk_user_id` | `users.users(id)` | Sí | RESTRICT |
| `bookings.bookings` | `fk_resource_id` | `resources.resources(id)` | Sí | RESTRICT |
| `bookings.incidents` | `fk_booking_id` | `bookings.bookings(id)` | No | RESTRICT |

Comportamiento esperado de la API:

- Eliminar un usuario o recurso con reservas asociadas viola la llave foránea; el servicio traduce `DataIntegrityViolationException` a una respuesta HTTP 409.
- La API no elimina reservas físicamente: la baja es lógica (estado CANCELADA, ver D7 en [[DECISIONS]]). La restricción `RESTRICT` sobre `fk_booking_id` protege el historial a nivel de base de datos.

### 6. Restricciones adicionales

| Restricción | Ubicación | Propósito |
|---|---|---|
| Valores válidos de `rol`, `categoria`, `estado` | CHECK en base de datos y enumeraciones en Java | Integridad a ambos niveles |
| `fecha_fin > fecha_inicio` | CHECK en `bookings` | Evitar rangos inválidos |
| `correo` y `codigo_estudiante` únicos | UNIQUE en `users` | Evitar duplicados |
| No solapamiento de reservas activas por recurso | Lógica de `booking-service` (consulta de solapamiento sobre RESERVADA y EN_PRESTAMO) | Regla de negocio |

Índices (propuesta): los generados por PK y UNIQUE, más índices sobre `bookings.fk_user_id`, `bookings.fk_resource_id` (idealmente junto con `estado` y fechas para la consulta de solapamiento) e `incidents.fk_booking_id`, que son las columnas de unión y filtrado más frecuentes.

### 7. Correspondencia con JPA (D8)

Las entidades y sus campos usan nombres en inglés; las columnas conservan los nombres en español mediante `@Column(name = "...")`, y el schema se declara en `@Table(schema = "...")`.

| Entidad | Campo Java (propuesto) | Columna |
|---|---|---|
| `User` | `id`, `studentCode`, `name`, `email`, `role` | `id`, `codigo_estudiante`, `nombre`, `correo`, `rol` |
| `Resource` | `id`, `name`, `category`, `status` | `id`, `nombre_recurso`, `categoria`, `estado` |
| `Booking` | `id`, `startDate`, `endDate`, `returnDate`, `status`, `userId`, `resourceId` | `id`, `fecha_inicio`, `fecha_fin`, `fecha_devolucion`, `estado`, `fk_user_id`, `fk_resource_id` |
| `Incident` | `id`, `damageDescription`, `reportDate`, `bookingId` | `id`, `descripcion_dano`, `fecha_reporte`, `fk_booking_id` |

Reglas de mapeo:

- `userId` y `resourceId` en `Booking` son campos `Long` simples. No hay `@ManyToOne` hacia `User` ni `Resource` (condición aprobada).
- Los campos de fecha usan `LocalDateTime` (columnas `TIMESTAMP`); las enumeraciones usan `@Enumerated(EnumType.STRING)`.
- Los valores de las enumeraciones (roles, categorías, estados) se almacenan y se exponen en español, con constantes Java idénticas (`RESERVADA`, `EN_PRESTAMO`, `ESTUDIANTE`, etc.).
- Las columnas `id` son `GENERATED ALWAYS AS IDENTITY`: las entidades usan `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Los nombres de campos Java son una propuesta y se confirman al implementar cada servicio.

### 8. Creación e inicialización

- La base `unispace` la crea la imagen de PostgreSQL a partir de `POSTGRES_DB`. Dos scripts en `db/init/`, montados en `/docker-entrypoint-initdb.d` y ejecutados en orden alfabético, crean el resto:
  - `01-schema.sql`: schemas, tablas, llaves foráneas, restricciones e índices, en el orden `users`, `resources`, `bookings`.
  - `02-seed.sql`: datos iniciales de demostración.
- Los servicios no crean ni modifican tablas: usan `ddl-auto=validate`, de modo que cualquier divergencia entre entidades y esquema falla al arrancar.
- Estos scripts cumplen el requisito de entrega de "script SQL con datos iniciales".
- Los datos iniciales (personas y correos ficticios, dominio `unispace.test`) incluyen 6 usuarios de los tres roles, 7 recursos de las tres categorías y estados, 5 reservas en los cuatro estados y 1 incidente. Las fechas de las reservas son relativas al momento del primer arranque y no se solapan.
- El script solo se ejecuta con el volumen vacío. Para reiniciar la base: `docker compose down -v` seguido de `docker compose up --build`.
- Las credenciales de PostgreSQL se pasan por variables de entorno con valores predeterminados de desarrollo (D6).

### 9. Pendientes de verificación

| Id | Pendiente |
|---|---|
| P10 | Usuarios de base de datos por servicio con permisos limitados a su schema (refuerzo opcional, no aprobado) |
| P11 | Constraint de exclusión en PostgreSQL para impedir solapamientos de forma atómica (opcional, no aprobado) |

## Véase También
- [[ARCHITECTURE]]
- [[DEVELOPMENT_PLAN]]
- [[DECISIONS]]

**Última modificación:** 2026-12-06