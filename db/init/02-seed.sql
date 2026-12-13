-- Unispace: datos iniciales de demostracion (personas y correos ficticios).
-- Las fechas son relativas al momento del primer arranque.

INSERT INTO users.users (codigo_estudiante, nombre, correo, rol) VALUES
    ('2021001', 'Laura Gómez',          'laura.gomez@unispace.test',     'ESTUDIANTE'),
    ('2021002', 'Carlos Ramírez',       'carlos.ramirez@unispace.test',  'ESTUDIANTE'),
    ('2022015', 'Valentina Rojas',      'valentina.rojas@unispace.test', 'ESTUDIANTE'),
    (NULL,      'Mauricio Herrera',     'mauricio.herrera@unispace.test','DOCENTE'),
    (NULL,      'Sandra Pineda',        'sandra.pineda@unispace.test',   'DOCENTE'),
    (NULL,      'Administrador Unispace','admin@unispace.test',          'ADMIN');

INSERT INTO resources.resources (nombre_recurso, categoria, estado) VALUES
    ('Laboratorio de Redes',             'LABORATORIO',  'DISPONIBLE'),
    ('Laboratorio de Sistemas Operativos','LABORATORIO', 'DISPONIBLE'),
    ('Sala de Estudio 101',              'SALA_ESTUDIO', 'DISPONIBLE'),
    ('Sala de Estudio 102',              'SALA_ESTUDIO', 'EN_MANTENIMIENTO'),
    ('Proyector portátil 01',            'EQUIPO',       'DISPONIBLE'),
    ('Proyector portátil 02',            'EQUIPO',       'FUERA_DE_SERVICIO'),
    ('Portátil de préstamo 01',          'EQUIPO',       'DISPONIBLE');

INSERT INTO bookings.bookings (fecha_inicio, fecha_fin, fecha_devolucion, estado, fk_user_id, fk_resource_id)
SELECT d.fecha_inicio, d.fecha_fin, d.fecha_devolucion, d.estado, u.id, r.id
FROM (VALUES
    ('laura.gomez@unispace.test',     'Laboratorio de Redes',
        date_trunc('day', LOCALTIMESTAMP) + INTERVAL '1 day 8 hours',
        date_trunc('day', LOCALTIMESTAMP) + INTERVAL '1 day 10 hours',
        NULL::timestamp, 'RESERVADA'),
    ('carlos.ramirez@unispace.test',  'Proyector portátil 01',
        LOCALTIMESTAMP - INTERVAL '1 hour',
        LOCALTIMESTAMP + INTERVAL '3 hours',
        NULL::timestamp, 'EN_PRESTAMO'),
    ('mauricio.herrera@unispace.test','Laboratorio de Sistemas Operativos',
        date_trunc('day', LOCALTIMESTAMP) - INTERVAL '3 days' + INTERVAL '14 hours',
        date_trunc('day', LOCALTIMESTAMP) - INTERVAL '3 days' + INTERVAL '16 hours',
        date_trunc('day', LOCALTIMESTAMP) - INTERVAL '3 days' + INTERVAL '15 hours 50 minutes', 'DEVUELTA'),
    ('valentina.rojas@unispace.test', 'Sala de Estudio 101',
        date_trunc('day', LOCALTIMESTAMP) + INTERVAL '2 days 10 hours',
        date_trunc('day', LOCALTIMESTAMP) + INTERVAL '2 days 12 hours',
        NULL::timestamp, 'CANCELADA'),
    ('sandra.pineda@unispace.test',   'Portátil de préstamo 01',
        date_trunc('day', LOCALTIMESTAMP) - INTERVAL '2 days' + INTERVAL '9 hours',
        date_trunc('day', LOCALTIMESTAMP) - INTERVAL '2 days' + INTERVAL '13 hours',
        date_trunc('day', LOCALTIMESTAMP) - INTERVAL '2 days' + INTERVAL '13 hours 20 minutes', 'DEVUELTA')
) AS d(correo, recurso, fecha_inicio, fecha_fin, fecha_devolucion, estado)
JOIN users.users u ON u.correo = d.correo
JOIN resources.resources r ON r.nombre_recurso = d.recurso;

INSERT INTO bookings.incidents (descripcion_dano, fk_booking_id)
SELECT 'La bisagra de la pantalla del portátil quedó floja y la tapa presenta rayones.', b.id
FROM bookings.bookings b
JOIN users.users u ON u.id = b.fk_user_id
WHERE u.correo = 'sandra.pineda@unispace.test' AND b.estado = 'DEVUELTA';
