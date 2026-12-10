-- =====================================================================================
-- UTN Opina · datos de prueba (seed.sql)
-- Se ejecuta después de schema.sql. Las contraseñas están guardadas con BCrypt (costo 12).
-- El administrador también lo crea la API al iniciar si no existe ninguno (CU13, observaciones);
-- se incluye aquí para que el seed sea completo y repetible.
--
-- Usuarios de prueba (contraseña entre paréntesis):
--   admin.opina              · administrador, primer ingreso pendiente (Inicial2026)
--   24817 Herrera, Camila    · activo, cuenta activa   (Camila2026)
--   22964 Luna, Federico     · activo, cuenta activa   (Federico2026)
--   23150 Domínguez, Tomás   · activo, cuenta pendiente de activación (para CU01)
--   25003 Ibarra, Lucía      · activo, cuenta pendiente de activación (para CU01)
--   24409 Sosa, Martina      · activo, cuenta pendiente de activación
--   21877 Quiroga, Nicolás   · INACTIVO, cuenta activa (Nicolas2026) (para CU02 alt. 6 y CU38)
--
-- Se completa en la etapa 10 (materias, docentes, asignaciones, opiniones, más alumnos).
-- =====================================================================================
SET client_min_messages = warning;
BEGIN;

-- ---------- Administrador (primer ingreso: debe cambiar la contraseña inicial)
INSERT INTO administrador (nombre_usuario, contrasena_hash, primer_ingreso) VALUES
    ('admin.opina', '$2a$12$nzbyIXmDEU4zeWfeCDKMx.yt58FjNjJyeLkus758DiG.cAFLI3zbG', TRUE);

-- ---------- Carreras
INSERT INTO carrera (nombre, estado) VALUES
    ('Ingeniería en Sistemas de Información', 'ACTIVO'),
    ('Ingeniería Industrial', 'ACTIVO'),
    ('Ingeniería Civil', 'ACTIVO'),
    ('Ingeniería Eléctrica', 'ACTIVO'),
    ('Tecnicatura Universitaria en Programación', 'INACTIVO');

-- ---------- Alumnos
INSERT INTO alumno (legajo, dni, nombre, apellido, correo_institucional, contrasena_hash, estado, estado_cuenta) VALUES
    (24817, '44123456', 'Camila',   'Herrera',   'cherrera@frsf.utn.edu.ar',   '$2a$12$uv.sqI/POIwG.8wEY5n5F.a8VDMANkd6rzOvJV6afl2hxh2tkdIxW', 'ACTIVO',   'ACTIVA'),
    (22964, '43301458', 'Federico', 'Luna',      'fluna@frsf.utn.edu.ar',      '$2a$12$HiMiVTBgIeFNwSdJvlqEM.tV3lLtP2yJaGelYRqKX1AF4.z.qQKm2', 'ACTIVO',   'ACTIVA'),
    (23150, '43870112', 'Tomás',    'Domínguez', 'tdominguez@frsf.utn.edu.ar', NULL,                                                           'ACTIVO',   'PENDIENTE_ACTIVACION'),
    (25003, '45011987', 'Lucía',    'Ibarra',    'libarra@frsf.utn.edu.ar',    NULL,                                                           'ACTIVO',   'PENDIENTE_ACTIVACION'),
    (24409, '44890235', 'Martina',  'Sosa',      'msosa@frsf.utn.edu.ar',      NULL,                                                           'ACTIVO',   'PENDIENTE_ACTIVACION'),
    (21877, '42566310', 'Nicolás',  'Quiroga',   'nquiroga@frsf.utn.edu.ar',   '$2a$12$t7IZnm0iJFvyRrrAJ8g5xemEsJI5jQcGRXcdTIuOAKZqpoL754Llu', 'INACTIVO', 'ACTIVA');

INSERT INTO alumno_carrera (legajo_alumno, id_carrera)
SELECT a.legajo, c.id
FROM (VALUES
        (24817, 'Ingeniería en Sistemas de Información'),
        (24817, 'Ingeniería Industrial'),
        (22964, 'Ingeniería en Sistemas de Información'),
        (23150, 'Ingeniería en Sistemas de Información'),
        (25003, 'Ingeniería Civil'),
        (24409, 'Ingeniería Industrial'),
        (21877, 'Ingeniería Eléctrica')
     ) AS v(legajo, carrera)
JOIN alumno a ON a.legajo = v.legajo
JOIN carrera c ON c.nombre = v.carrera AND c.estado = 'ACTIVO';

COMMIT;
