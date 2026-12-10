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
--   10 alumnos más con cuenta activa (Opina2026), autores de las opiniones de ejemplo
--
-- Opiniones por docente, materia y carrera (para CU07 y CU08, mínimo de 3 opiniones):
--   ISI · Bases de Datos          Gómez 5 · Ferreyra 3 (justo el mínimo) · Acosta 2
--   ISI · Diseño de Sist. de Inf. Paredes 4 · Medina 3 · Benítez 3 (docente INACTIVO)
--   ISI · Análisis de Sist. de I. Ferreyra 3 (desasignado y reasignado) · Ríos 1
--   ISI · Probabilidad y Estad.   Villalba 3 (asignación INACTIVA) · Medina 1 · Gómez 0
--   IND · Probabilidad y Estad.   Medina 2 (con la de ISI suma 3, pero se cuentan por combinación)
--   ISI · Comunicación de Datos   Ríos 0 · Paredes 0
--   ISI · Física II               sin docentes asociados
--   Civil y Eléctrica             sin materias (CU07, alt. 4)
--
-- Se completa en la etapa 10.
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
    (21877, '42566310', 'Nicolás',  'Quiroga',   'nquiroga@frsf.utn.edu.ar',   '$2a$12$t7IZnm0iJFvyRrrAJ8g5xemEsJI5jQcGRXcdTIuOAKZqpoL754Llu', 'INACTIVO', 'ACTIVA'),
    -- Autores de las opiniones de ejemplo (contraseña Opina2026)
    (23410, '43512874', 'Agustina', 'Benavídez', 'abenavidez@frsf.utn.edu.ar', '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (22781, '43025569', 'Joaquín',  'Cabrera',   'jcabrera@frsf.utn.edu.ar',   '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (24125, '44301772', 'Valentina','Díaz',      'vdiaz@frsf.utn.edu.ar',      '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (23698, '43788410', 'Mateo',    'Espinoza',  'mespinoza@frsf.utn.edu.ar',  '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (24902, '44955013', 'Sofía',    'Giménez',   'sgimenez@frsf.utn.edu.ar',   '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (22315, '42987164', 'Bruno',    'Molina',    'bmolina@frsf.utn.edu.ar',    '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (23987, '44012398', 'Florencia','Ortiz',     'fortiz@frsf.utn.edu.ar',     '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (24560, '44620541', 'Lautaro',  'Pereyra',   'lpereyra@frsf.utn.edu.ar',   '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (25110, '45230967', 'Julieta',  'Romero',    'jromero@frsf.utn.edu.ar',    '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA'),
    (22048, '42711835', 'Ignacio',  'Torres',    'itorres@frsf.utn.edu.ar',    '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q', 'ACTIVO',   'ACTIVA');

INSERT INTO alumno_carrera (legajo_alumno, id_carrera)
SELECT a.legajo, c.id
FROM (VALUES
        (24817, 'Ingeniería en Sistemas de Información'),
        (24817, 'Ingeniería Industrial'),
        (22964, 'Ingeniería en Sistemas de Información'),
        (23150, 'Ingeniería en Sistemas de Información'),
        (25003, 'Ingeniería Civil'),
        (24409, 'Ingeniería Industrial'),
        (21877, 'Ingeniería Eléctrica'),
        (23410, 'Ingeniería en Sistemas de Información'),
        (22781, 'Ingeniería en Sistemas de Información'),
        (24125, 'Ingeniería en Sistemas de Información'),
        (23698, 'Ingeniería en Sistemas de Información'),
        (24902, 'Ingeniería en Sistemas de Información'),
        (22315, 'Ingeniería en Sistemas de Información'),
        (22315, 'Ingeniería Industrial'),
        (23987, 'Ingeniería Industrial'),
        (24560, 'Ingeniería Industrial'),
        (25110, 'Ingeniería en Sistemas de Información'),
        (22048, 'Ingeniería en Sistemas de Información')
     ) AS v(legajo, carrera)
JOIN alumno a ON a.legajo = v.legajo
JOIN carrera c ON c.nombre = v.carrera AND c.estado = 'ACTIVO';

-- ---------- Materias (las del prototipo; "Sistemas de Gestión" inactiva)
INSERT INTO materia (nombre, descripcion, estado) VALUES
    ('Análisis Matemático I', NULL, 'ACTIVO'),
    ('Álgebra y Geometría Analítica', NULL, 'ACTIVO'),
    ('Algoritmos y Estructuras de Datos', NULL, 'ACTIVO'),
    ('Arquitectura de Computadoras', NULL, 'ACTIVO'),
    ('Sistemas y Procesos de Negocio', NULL, 'ACTIVO'),
    ('Análisis de Sistemas de Información', NULL, 'ACTIVO'),
    ('Paradigmas de Programación', NULL, 'ACTIVO'),
    ('Sintaxis y Semántica de los Lenguajes', NULL, 'ACTIVO'),
    ('Física II', NULL, 'ACTIVO'),
    ('Probabilidad y Estadística', 'Estadística descriptiva, probabilidad, variables aleatorias, inferencia y pruebas de hipótesis.', 'ACTIVO'),
    ('Diseño de Sistemas de Información', 'Modelado de sistemas de información orientados a objetos: casos de uso, diagramas de clases, de secuencia y de estados, y su paso a código.', 'ACTIVO'),
    ('Bases de Datos', 'Modelo relacional, SQL, normalización, transacciones y bases de datos NoSQL.', 'ACTIVO'),
    ('Comunicación de Datos', 'Señales, medios de transmisión, codificación y protocolos de enlace de datos.', 'ACTIVO'),
    ('Desarrollo de Software', NULL, 'ACTIVO'),
    ('Sistemas Operativos', NULL, 'ACTIVO'),
    ('Redes de Datos', NULL, 'ACTIVO'),
    ('Administración de Sistemas de Información', NULL, 'ACTIVO'),
    ('Simulación', NULL, 'ACTIVO'),
    ('Ingeniería y Calidad de Software', NULL, 'ACTIVO'),
    ('Investigación Operativa', NULL, 'ACTIVO'),
    ('Inteligencia Artificial', NULL, 'ACTIVO'),
    ('Proyecto Final', NULL, 'ACTIVO'),
    ('Sistemas de Gestión', NULL, 'INACTIVO'),
    ('Ciencia de Datos', NULL, 'ACTIVO'),
    ('Seguridad en los Sistemas', NULL, 'ACTIVO'),
    ('Química General', NULL, 'ACTIVO');

-- ---------- Planes de estudio (carrera, materia, año). Civil y Eléctrica quedan sin materias (CU07, alt. 4).
INSERT INTO carrera_materia (id_carrera, id_materia, anio_plan)
SELECT c.id, m.id, v.anio
FROM (VALUES
        ('Ingeniería en Sistemas de Información', 'Análisis Matemático I', 1),
        ('Ingeniería en Sistemas de Información', 'Álgebra y Geometría Analítica', 1),
        ('Ingeniería en Sistemas de Información', 'Algoritmos y Estructuras de Datos', 1),
        ('Ingeniería en Sistemas de Información', 'Arquitectura de Computadoras', 1),
        ('Ingeniería en Sistemas de Información', 'Sistemas y Procesos de Negocio', 1),
        ('Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', 2),
        ('Ingeniería en Sistemas de Información', 'Paradigmas de Programación', 2),
        ('Ingeniería en Sistemas de Información', 'Sintaxis y Semántica de los Lenguajes', 2),
        ('Ingeniería en Sistemas de Información', 'Física II', 2),
        ('Ingeniería en Sistemas de Información', 'Probabilidad y Estadística', 2),
        ('Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', 3),
        ('Ingeniería en Sistemas de Información', 'Bases de Datos', 3),
        ('Ingeniería en Sistemas de Información', 'Comunicación de Datos', 3),
        ('Ingeniería en Sistemas de Información', 'Desarrollo de Software', 3),
        ('Ingeniería en Sistemas de Información', 'Sistemas Operativos', 3),
        ('Ingeniería en Sistemas de Información', 'Redes de Datos', 4),
        ('Ingeniería en Sistemas de Información', 'Administración de Sistemas de Información', 4),
        ('Ingeniería en Sistemas de Información', 'Simulación', 4),
        ('Ingeniería en Sistemas de Información', 'Ingeniería y Calidad de Software', 4),
        ('Ingeniería en Sistemas de Información', 'Investigación Operativa', 4),
        ('Ingeniería en Sistemas de Información', 'Inteligencia Artificial', 5),
        ('Ingeniería en Sistemas de Información', 'Proyecto Final', 5),
        ('Ingeniería en Sistemas de Información', 'Sistemas de Gestión', 5),
        ('Ingeniería en Sistemas de Información', 'Ciencia de Datos', 5),
        ('Ingeniería en Sistemas de Información', 'Seguridad en los Sistemas', 5),
        ('Ingeniería Industrial', 'Análisis Matemático I', 1),
        ('Ingeniería Industrial', 'Química General', 1),
        ('Ingeniería Industrial', 'Probabilidad y Estadística', 2),
        ('Ingeniería Industrial', 'Física II', 2),
        ('Ingeniería Industrial', 'Investigación Operativa', 3),
        ('Tecnicatura Universitaria en Programación', 'Algoritmos y Estructuras de Datos', 1),
        ('Tecnicatura Universitaria en Programación', 'Bases de Datos', 2)
     ) AS v(carrera, materia, anio)
JOIN carrera c ON c.nombre = v.carrera
JOIN materia m ON m.nombre = v.materia;

-- ---------- Docentes (los del prototipo; Benítez inactivo)
INSERT INTO docente (dni, nombre, apellido, estado) VALUES
    ('27456123', 'Laura',    'Gómez',    'ACTIVO'),
    ('25789456', 'Martín',   'Ferreyra', 'ACTIVO'),
    ('29123789', 'Sofía',    'Paredes',  'ACTIVO'),
    ('22654987', 'Ricardo',  'Villalba', 'ACTIVO'),
    ('31258741', 'Julieta',  'Acosta',   'ACTIVO'),
    ('20147852', 'Hugo',     'Benítez',  'INACTIVO'),
    ('28963258', 'Carolina', 'Medina',   'ACTIVO'),
    ('26321478', 'Pablo',    'Ríos',     'ACTIVO');

-- ---------- Asignaciones docentes. Benítez quedó inactivo con su asignación (decisión 5);
-- Villalba ya no dicta Probabilidad en ISI; Ferreyra fue desasignado y vuelto a asignar en Análisis de Sistemas.
INSERT INTO asignacion_docente (dni_docente, id_carrera_materia, fecha_alta, fecha_baja, estado)
SELECT v.dni, cm.id, v.alta::date, v.baja::date, v.estado
FROM (VALUES
        ('27456123', 'Ingeniería en Sistemas de Información', 'Bases de Datos',                      '2024-03-01', NULL,         'ACTIVO'),
        ('25789456', 'Ingeniería en Sistemas de Información', 'Bases de Datos',                      '2024-03-01', NULL,         'ACTIVO'),
        ('31258741', 'Ingeniería en Sistemas de Información', 'Bases de Datos',                      '2026-03-01', NULL,         'ACTIVO'),
        ('29123789', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información',   '2023-03-01', NULL,         'ACTIVO'),
        ('28963258', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información',   '2024-03-01', NULL,         'ACTIVO'),
        ('20147852', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información',   '2022-03-01', '2026-02-27', 'INACTIVO'),
        ('25789456', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2024-03-01', '2025-07-31', 'INACTIVO'),
        ('25789456', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2026-03-01', NULL,         'ACTIVO'),
        ('26321478', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2025-03-01', NULL,         'ACTIVO'),
        ('22654987', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística',          '2022-03-01', '2025-12-19', 'INACTIVO'),
        ('28963258', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística',          '2025-03-01', NULL,         'ACTIVO'),
        ('27456123', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística',          '2026-03-01', NULL,         'ACTIVO'),
        ('28963258', 'Ingeniería Industrial',                 'Probabilidad y Estadística',          '2025-03-01', NULL,         'ACTIVO'),
        ('26321478', 'Ingeniería en Sistemas de Información', 'Comunicación de Datos',               '2025-03-01', NULL,         'ACTIVO'),
        ('29123789', 'Ingeniería en Sistemas de Información', 'Comunicación de Datos',               '2025-03-01', NULL,         'ACTIVO')
     ) AS v(dni, carrera, materia, alta, baja, estado)
JOIN carrera c ON c.nombre = v.carrera
JOIN materia m ON m.nombre = v.materia
JOIN carrera_materia cm ON cm.id_carrera = c.id AND cm.id_materia = m.id;

-- ---------- Materias en curso de Camila (para CU09; en Bases de Datos ya opinó sobre Gómez, para CU10)
INSERT INTO materia_en_curso (legajo_alumno, id_carrera_materia, fecha_registro)
SELECT 24817, cm.id, DATE '2026-03-10'
FROM (VALUES
        ('Ingeniería en Sistemas de Información', 'Bases de Datos'),
        ('Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información'),
        ('Ingeniería en Sistemas de Información', 'Comunicación de Datos'),
        ('Ingeniería Industrial',                 'Probabilidad y Estadística')
     ) AS v(carrera, materia)
JOIN carrera c ON c.nombre = v.carrera
JOIN materia m ON m.nombre = v.materia
JOIN carrera_materia cm ON cm.id_carrera = c.id AND cm.id_materia = m.id;

-- ---------- Cuestionario (RF10): 2 preguntas Sí/No y 5 puntuadas de 1 a 5 arañas
INSERT INTO pregunta (orden, texto, tipo, caracteristica) VALUES
    (1, '¿Este docente fue profesor tuyo en esta materia?', 'SI_NO', NULL),
    (2, '¿Cómo calificarías la claridad del docente al explicar los contenidos de la materia?', 'PUNTUACION', 'Claridad al explicar'),
    (3, '¿Cómo calificarías el trato y la predisposición del docente hacia los estudiantes?', 'PUNTUACION', 'Trato y predisposición'),
    (4, '¿Cómo calificarías la dinámica de las clases en cuanto a interés y participación?', 'PUNTUACION', 'Dinámica de las clases'),
    (5, '¿Cómo calificarías la adecuación de las explicaciones al nivel y a los conocimientos esperados para la materia?', 'PUNTUACION', 'Adecuación de las explicaciones'),
    (6, '¿Cómo calificarías la adecuación del nivel de exigencia del docente respecto de los contenidos y objetivos de la materia?', 'PUNTUACION', 'Nivel de exigencia'),
    (7, '¿Recomendarías cursar esta materia con este docente?', 'SI_NO', NULL);

-- ---------- Opiniones de ejemplo: p1 y p7 son Sí/No; p2 a p6, arañas de 1 a 5.
CREATE TEMP TABLE semilla_opinion (
    legajo INTEGER, dni CHAR(8), carrera TEXT, materia TEXT, fecha TIMESTAMP,
    p1 BOOLEAN, p2 SMALLINT, p3 SMALLINT, p4 SMALLINT, p5 SMALLINT, p6 SMALLINT, p7 BOOLEAN
) ON COMMIT DROP;

INSERT INTO semilla_opinion VALUES
    -- ISI · Bases de Datos · Gómez (5 opiniones; una de alguien que no la tuvo de profesora, igual cuenta)
    (24817, '27456123', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-05-12 10:15', TRUE,  5, 4, 4, 5, 4, TRUE),
    (22964, '27456123', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-05-14 18:40', TRUE,  4, 5, 4, 4, 3, TRUE),
    (23410, '27456123', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-06-02 09:05', FALSE, 3, 4, 3, 4, 3, TRUE),
    (22781, '27456123', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-06-20 21:30', TRUE,  5, 5, 4, 5, 4, TRUE),
    (24125, '27456123', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-07-01 11:00', TRUE,  4, 4, 5, 4, 4, FALSE),
    -- ISI · Bases de Datos · Ferreyra (3: justo el mínimo)
    (22964, '25789456', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-05-15 08:20', TRUE,  4, 3, 3, 4, 3, TRUE),
    (23698, '25789456', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-06-11 16:45', TRUE,  3, 4, 3, 3, 4, FALSE),
    (24902, '25789456', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-06-30 19:10', TRUE,  4, 4, 3, 4, 3, TRUE),
    -- ISI · Bases de Datos · Acosta (2: no alcanza)
    (22315, '31258741', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-06-05 14:00', TRUE,  2, 3, 2, 2, 3, FALSE),
    (25110, '31258741', 'Ingeniería en Sistemas de Información', 'Bases de Datos', '2026-06-18 10:30', TRUE,  3, 2, 3, 2, 2, FALSE),
    -- ISI · Diseño de Sistemas de Información · Paredes (4)
    (22964, '29123789', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-05-20 12:00', TRUE,  5, 5, 5, 4, 5, TRUE),
    (23410, '29123789', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-05-22 17:25', TRUE,  5, 4, 5, 5, 4, TRUE),
    (22781, '29123789', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-06-03 09:50', TRUE,  4, 5, 4, 5, 5, TRUE),
    (24125, '29123789', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-06-25 20:15', FALSE, 5, 5, 4, 4, 4, TRUE),
    -- ISI · Diseño de Sistemas de Información · Medina (3)
    (23698, '28963258', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-05-28 11:40', TRUE,  4, 4, 4, 4, 4, TRUE),
    (24902, '28963258', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-06-08 15:05', TRUE,  4, 5, 4, 4, 3, TRUE),
    (22315, '28963258', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2026-06-21 18:55', TRUE,  4, 4, 5, 4, 4, TRUE),
    -- ISI · Diseño de Sistemas de Información · Benítez (3, docente inactivo: sus opiniones siguen consultables)
    (25110, '20147852', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2025-10-14 10:10', TRUE,  3, 4, 4, 3, 4, TRUE),
    (22048, '20147852', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2025-11-03 13:35', TRUE,  4, 4, 3, 4, 4, FALSE),
    (22964, '20147852', 'Ingeniería en Sistemas de Información', 'Diseño de Sistemas de Información', '2025-11-20 09:00', TRUE,  4, 3, 4, 4, 4, TRUE),
    -- ISI · Análisis de Sistemas de Información · Ferreyra (3, de su asignación anterior y de la actual) y Ríos (1)
    (23410, '25789456', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2025-06-10 16:00', TRUE,  3, 4, 3, 4, 4, TRUE),
    (22781, '25789456', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2026-04-22 10:45', TRUE,  4, 3, 4, 3, 3, FALSE),
    (22048, '25789456', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2026-05-30 19:20', TRUE,  4, 4, 4, 3, 4, TRUE),
    (24125, '26321478', 'Ingeniería en Sistemas de Información', 'Análisis de Sistemas de Información', '2026-06-12 12:30', TRUE,  4, 4, 4, 4, 4, TRUE),
    -- ISI · Probabilidad y Estadística · Villalba (3, asignación inactiva) y Medina (1)
    (23698, '22654987', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística', '2025-09-08 08:30', TRUE,  3, 2, 3, 3, 2, FALSE),
    (24902, '22654987', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística', '2025-10-01 17:15', TRUE,  3, 3, 2, 3, 3, FALSE),
    (25110, '22654987', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística', '2025-11-12 11:50', TRUE,  2, 3, 3, 3, 3, TRUE),
    (22048, '28963258', 'Ingeniería en Sistemas de Información', 'Probabilidad y Estadística', '2026-06-15 14:25', TRUE,  4, 4, 4, 4, 4, TRUE),
    -- IND · Probabilidad y Estadística · Medina (2)
    (23987, '28963258', 'Ingeniería Industrial', 'Probabilidad y Estadística', '2026-06-09 10:00', TRUE,  4, 5, 4, 4, 4, TRUE),
    (24560, '28963258', 'Ingeniería Industrial', 'Probabilidad y Estadística', '2026-06-27 16:40', TRUE,  5, 4, 4, 4, 4, TRUE);

INSERT INTO opinion (legajo_alumno, dni_docente, id_carrera_materia, fecha_registro)
SELECT s.legajo, s.dni, cm.id, s.fecha
FROM semilla_opinion s
JOIN carrera c ON c.nombre = s.carrera
JOIN materia m ON m.nombre = s.materia
JOIN carrera_materia cm ON cm.id_carrera = c.id AND cm.id_materia = m.id;

INSERT INTO respuesta (id_opinion, id_pregunta, valor_aranias, valor_si_no)
SELECT o.id, p.id,
       CASE p.orden WHEN 2 THEN s.p2 WHEN 3 THEN s.p3 WHEN 4 THEN s.p4 WHEN 5 THEN s.p5 WHEN 6 THEN s.p6 END,
       CASE p.orden WHEN 1 THEN s.p1 WHEN 7 THEN s.p7 END
FROM semilla_opinion s
JOIN carrera c ON c.nombre = s.carrera
JOIN materia m ON m.nombre = s.materia
JOIN carrera_materia cm ON cm.id_carrera = c.id AND cm.id_materia = m.id
JOIN opinion o ON o.legajo_alumno = s.legajo AND o.dni_docente = s.dni AND o.id_carrera_materia = cm.id
CROSS JOIN pregunta p;

COMMIT;
