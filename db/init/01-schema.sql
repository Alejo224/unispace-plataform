-- Unispace: schemas, tablas, llaves foraneas y restricciones.
-- Cada microservicio es propietario de un schema. Las llaves foraneas entre
-- schemas son un compromiso arquitectonico para cumplir el requisito academico
-- y no representan aislamiento completo de datos (ver docs/DATABASE.md).

CREATE SCHEMA users;
CREATE SCHEMA resources;
CREATE SCHEMA bookings;

CREATE TABLE users.users (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    codigo_estudiante VARCHAR(20),
    nombre            VARCHAR(100) NOT NULL,
    correo            VARCHAR(150) NOT NULL,
    rol               VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_codigo_estudiante UNIQUE (codigo_estudiante),
    CONSTRAINT uq_users_correo UNIQUE (correo),
    CONSTRAINT ck_users_rol CHECK (rol IN ('ESTUDIANTE', 'DOCENTE', 'ADMIN')),
    CONSTRAINT ck_users_estudiante_codigo CHECK (rol <> 'ESTUDIANTE' OR codigo_estudiante IS NOT NULL)
);

CREATE TABLE resources.resources (
    id             BIGINT GENERATED ALWAYS AS IDENTITY,
    nombre_recurso VARCHAR(120) NOT NULL,
    categoria      VARCHAR(30)  NOT NULL,
    estado         VARCHAR(30)  NOT NULL DEFAULT 'DISPONIBLE',
    CONSTRAINT pk_resources PRIMARY KEY (id),
    CONSTRAINT ck_resources_categoria CHECK (categoria IN ('LABORATORIO', 'SALA_ESTUDIO', 'EQUIPO')),
    CONSTRAINT ck_resources_estado CHECK (estado IN ('DISPONIBLE', 'EN_MANTENIMIENTO', 'FUERA_DE_SERVICIO'))
);

CREATE TABLE bookings.bookings (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    fecha_inicio     TIMESTAMP   NOT NULL,
    fecha_fin        TIMESTAMP   NOT NULL,
    fecha_devolucion TIMESTAMP,
    estado           VARCHAR(20) NOT NULL DEFAULT 'RESERVADA',
    fk_user_id       BIGINT      NOT NULL,
    fk_resource_id   BIGINT      NOT NULL,
    CONSTRAINT pk_bookings PRIMARY KEY (id),
    CONSTRAINT ck_bookings_estado CHECK (estado IN ('RESERVADA', 'EN_PRESTAMO', 'DEVUELTA', 'CANCELADA')),
    CONSTRAINT ck_bookings_fechas CHECK (fecha_fin > fecha_inicio),
    CONSTRAINT fk_bookings_users FOREIGN KEY (fk_user_id)
        REFERENCES users.users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_resources FOREIGN KEY (fk_resource_id)
        REFERENCES resources.resources (id) ON DELETE RESTRICT
);

CREATE TABLE bookings.incidents (
    id               BIGINT GENERATED ALWAYS AS IDENTITY,
    descripcion_dano TEXT      NOT NULL,
    fecha_reporte    TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP,
    fk_booking_id    BIGINT    NOT NULL,
    CONSTRAINT pk_incidents PRIMARY KEY (id),
    CONSTRAINT fk_incidents_bookings FOREIGN KEY (fk_booking_id)
        REFERENCES bookings.bookings (id) ON DELETE RESTRICT
);

CREATE INDEX idx_bookings_user ON bookings.bookings (fk_user_id);
CREATE INDEX idx_bookings_resource_overlap
    ON bookings.bookings (fk_resource_id, estado, fecha_inicio, fecha_fin);
CREATE INDEX idx_incidents_booking ON bookings.incidents (fk_booking_id);