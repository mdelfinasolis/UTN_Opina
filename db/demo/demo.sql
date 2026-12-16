-- =====================================================================================
-- UTN Opina · datos de demostración (demo.sql)
-- Opcional. Agrega docentes, alumnos, asignaciones y opiniones inventadas para que la aplicación
-- tenga más contenido. Orden de carga: schema.sql → seed.sql → demo/planes_de_estudio.sql → demo.sql
--
--   docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/demo/planes_de_estudio.sql
--   docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/demo/demo.sql
--
-- Está en una subcarpeta para que el arranque automático de PostgreSQL (docker-entrypoint-initdb.d,
-- que ejecuta los .sql de db/) no lo cargue: las pruebas de punta a punta esperan solo el seed.
-- No modifica los casos de seed.sql: las opiniones nuevas son de alumnos nuevos y sobre asignaciones nuevas.
--
-- Contenido:
--   18 docentes nuevos, cada uno con una "calidad" base de la que salen sus puntajes.
--   70 alumnos nuevos (legajos 26001 a 26070, contraseña Opina2026) repartidos en las 5 carreras;
--   5 con la cuenta pendiente.
--   Asignaciones sobre los planes oficiales: casi todas las materias de ISI con 1 a 3 docentes y
--   algunas de Industrial, Civil, Eléctrica y Mecánica; opiniones de 0 a 12 por docente, así hay
--   docentes con valoración y docentes que todavía no llegan al mínimo de 3.
--   Camila suma Desarrollo de Software y Sistemas Operativos a sus materias en curso.
-- Los datos son deterministas: cada carga produce exactamente lo mismo.
-- =====================================================================================
SET client_min_messages = warning;
BEGIN;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM carrera WHERE nombre = 'Ingeniería Mecánica' AND estado = 'ACTIVO') THEN
        RAISE EXCEPTION 'Cargá primero db/demo/planes_de_estudio.sql: demo.sql asigna docentes sobre los planes oficiales.';
    END IF;
END $$;

-- ---------- Descripciones de algunas materias (las que no tienen)
UPDATE materia SET descripcion = v.descripcion
FROM (VALUES
        ('Análisis Matemático I', 'Funciones, límites, derivadas, integrales y sus aplicaciones.'),
        ('Álgebra y Geometría Analítica', 'Vectores, matrices, sistemas de ecuaciones, espacios vectoriales y cónicas.'),
        ('Algoritmos y Estructuras de Datos', 'Resolución de problemas con algoritmos, estructuras de datos básicas y programación estructurada.'),
        ('Paradigmas de Programación', 'Programación orientada a objetos, funcional y lógica.'),
        ('Desarrollo de Software', 'Proceso de desarrollo, metodologías ágiles, control de versiones y pruebas.'),
        ('Sistemas Operativos', 'Procesos, planificación, memoria, sistemas de archivos y concurrencia.'),
        ('Redes de Datos', 'Modelo TCP/IP, direccionamiento, enrutamiento y servicios de red.'),
        ('Inteligencia Artificial', 'Búsqueda, representación del conocimiento y aprendizaje automático.'),
        ('Ciencia de Datos', 'Preparación, análisis y visualización de datos; modelos predictivos.'),
        ('Seguridad en los Sistemas', 'Criptografía, control de acceso, vulnerabilidades y gestión de la seguridad.'),
        ('Termodinámica', 'Principios de la termodinámica, ciclos y sus aplicaciones.'),
        ('Termodinámica y Máquinas Térmicas', 'Principios de la termodinámica, ciclos y máquinas térmicas.'),
        ('Estabilidad', 'Equilibrio de cuerpos rígidos, esfuerzos internos y resistencia de materiales.'),
        ('Tecnología del Hormigón', 'Materiales, dosificación, ensayos y control de calidad del hormigón.'),
        ('Hidráulica General y Aplicada', 'Hidrostática, hidrodinámica y escurrimiento en conductos y canales.'),
        ('Estudio del Trabajo (Integradora)', 'Métodos de trabajo, medición de tiempos y organización de puestos.'),
        ('Electrotecnia I', 'Circuitos de corriente continua y alterna, potencia y medición.'),
        ('Mecánica Racional', 'Cinemática y dinámica del punto y del cuerpo rígido.')
     ) AS v(nombre, descripcion)
WHERE materia.nombre = v.nombre AND materia.descripcion IS NULL;

-- ---------- Docentes: los nuevos y, para generar puntajes, la calidad base de cada uno (1 a 5)
CREATE TEMP TABLE demo_docente (dni CHAR(8), nombre TEXT, apellido TEXT, calidad NUMERIC, nuevo BOOLEAN) ON COMMIT DROP;
INSERT INTO demo_docente VALUES
    ('30112458', 'Gabriel',   'Sánchez',   4.3, TRUE),
    ('27845963', 'Mariana',   'López',     3.6, TRUE),
    ('24519873', 'Diego',     'Fernández', 2.6, TRUE),
    ('32478156', 'Valeria',   'Castro',    4.6, TRUE),
    ('23698741', 'Jorge',     'Rodríguez', 3.1, TRUE),
    ('29874512', 'Natalia',   'Suárez',    4.0, TRUE),
    ('26541298', 'Fernando',  'Aguirre',   2.2, TRUE),
    ('31589647', 'Lorena',    'Peralta',   3.9, TRUE),
    ('25963147', 'Esteban',   'Godoy',     3.3, TRUE),
    ('33147852', 'Paula',     'Rojas',     4.4, TRUE),
    ('28457136', 'Sergio',    'Navarro',   2.9, TRUE),
    ('30789654', 'Silvina',   'Ojeda',     3.7, TRUE),
    ('27159348', 'Andrés',    'Correa',    4.1, TRUE),
    ('34215789', 'Daniela',   'Vega',      3.4, TRUE),
    ('26874135', 'Alejandro', 'Ruiz',      2.7, TRUE),
    ('32654781', 'Cecilia',   'Morales',   4.8, TRUE),
    ('29458712', 'Leandro',   'Blanco',    3.5, TRUE),
    ('31024587', 'Verónica',  'Gutiérrez', 3.0, TRUE),
    ('27456123', 'Laura',     'Gómez',     4.2, FALSE);  -- ya existe en seed.sql

INSERT INTO docente (dni, nombre, apellido, estado)
SELECT dni, nombre, apellido, 'ACTIVO' FROM demo_docente WHERE nuevo;

-- ---------- Alumnos nuevos (contraseña Opina2026). Uno de cada 14 tiene la cuenta pendiente.
INSERT INTO alumno (legajo, dni, nombre, apellido, correo_institucional, contrasena_hash, estado, estado_cuenta)
SELECT 26000 + i,
       '46' || lpad(i::text, 6, '0'),
       n.nombre,
       a.apellido,
       lower(translate(left(n.nombre, 1) || a.apellido, 'ÁÉÍÓÚáéíóúÑñÜü', 'AEIOUaeiouNnUu')) || (26000 + i) || '@frsf.utn.edu.ar',
       CASE WHEN i % 14 = 0 THEN NULL ELSE '$2a$12$BBJ6ZCnQ2XpFKKiXxW8t5OBNVKuL7vjYplFm07bs1tDVsNcndva4q' END,
       'ACTIVO',
       CASE WHEN i % 14 = 0 THEN 'PENDIENTE_ACTIVACION' ELSE 'ACTIVA' END
FROM generate_series(1, 70) AS i
JOIN LATERAL (SELECT (ARRAY['Agustín','Micaela','Santiago','Rocío','Facundo','Milagros','Gonzalo','Antonella',
        'Emiliano','Abril','Franco','Carla','Thiago','Guadalupe','Lucas','Martina','Ramiro','Delfina',
        'Tomás','Paula','Ezequiel','Brenda','Nahuel','Candela','Matías','Josefina','Julián','Pilar',
        'Maximiliano','Victoria','Benjamín','Lourdes','Alan','Ailén','Kevin'])[1 + (i * 8) % 35] AS nombre) n ON TRUE
JOIN LATERAL (SELECT (ARRAY['García','Martínez','Pérez','González','Romero','Álvarez','Acuña','Bustos','Cáceres',
        'Ferrari','Gauna','Ibáñez','Juárez','Ledesma','Maldonado','Núñez','Olivera','Ponce','Quintana',
        'Ramírez','Salinas','Toledo','Urquiza','Vera','Zalazar','Benítez','Campos','Duarte','Escobar',
        'Figueroa','Herrera','Lucero','Miranda','Paz','Rivero','Silva','Villalobos'])[1 + (i * 11) % 37] AS apellido) a ON TRUE;

-- Carreras: de cada 10, 5 en Sistemas, 2 en Industrial y 1 en Civil, Eléctrica y Mecánica; algunos de Sistemas
-- también en Industrial.
INSERT INTO alumno_carrera (legajo_alumno, id_carrera)
SELECT 26000 + i, c.id
FROM generate_series(1, 70) AS i
JOIN carrera c ON c.estado = 'ACTIVO' AND c.nombre = CASE
        WHEN i % 10 < 5 THEN 'Ingeniería en Sistemas de Información'
        WHEN i % 10 < 7 THEN 'Ingeniería Industrial'
        WHEN i % 10 = 7 THEN 'Ingeniería Civil'
        WHEN i % 10 = 8 THEN 'Ingeniería Eléctrica'
        ELSE 'Ingeniería Mecánica' END
UNION
SELECT 26000 + i, c.id
FROM generate_series(1, 70) AS i
JOIN carrera c ON c.nombre = 'Ingeniería Industrial' AND c.estado = 'ACTIVO'
WHERE i % 10 < 5 AND i % 9 = 0;

-- ---------- Asignaciones nuevas y cuántas opiniones tiene cada una
CREATE TEMP TABLE demo_asignacion (dni CHAR(8), carrera TEXT, materia TEXT, alta DATE, opiniones INTEGER) ON COMMIT DROP;
INSERT INTO demo_asignacion VALUES
    -- Sistemas, 1.º año
    ('30112458', 'Ingeniería en Sistemas de Información', 'Análisis Matemático I',               '2020-03-01',  9),
    ('24519873', 'Ingeniería en Sistemas de Información', 'Análisis Matemático I',               '2022-03-01',  6),
    ('32478156', 'Ingeniería en Sistemas de Información', 'Álgebra y Geometría Analítica',       '2019-03-01', 11),
    ('26541298', 'Ingeniería en Sistemas de Información', 'Álgebra y Geometría Analítica',       '2023-03-01',  4),
    ('29874512', 'Ingeniería en Sistemas de Información', 'Algoritmos y Estructuras de Datos',   '2018-03-01', 12),
    ('23698741', 'Ingeniería en Sistemas de Información', 'Algoritmos y Estructuras de Datos',   '2021-03-01',  7),
    ('29458712', 'Ingeniería en Sistemas de Información', 'Algoritmos y Estructuras de Datos',   '2026-03-01',  2),
    ('25963147', 'Ingeniería en Sistemas de Información', 'Arquitectura de Computadoras',        '2020-03-01',  5),
    ('30789654', 'Ingeniería en Sistemas de Información', 'Sistemas y Procesos de Negocio',      '2021-03-01',  6),
    ('27845963', 'Ingeniería en Sistemas de Información', 'Sistemas y Procesos de Negocio',      '2024-03-01',  3),
    -- Sistemas, 2.º año
    ('33147852', 'Ingeniería en Sistemas de Información', 'Paradigmas de Programación',          '2019-03-01',  8),
    ('28457136', 'Ingeniería en Sistemas de Información', 'Paradigmas de Programación',          '2023-03-01',  5),
    ('27159348', 'Ingeniería en Sistemas de Información', 'Sintaxis y Semántica de los Lenguajes','2020-03-01', 7),
    -- Sistemas, 3.º año (Sistemas Operativos es de 2.º)
    ('32654781', 'Ingeniería en Sistemas de Información', 'Desarrollo de Software',              '2021-03-01', 10),
    ('31589647', 'Ingeniería en Sistemas de Información', 'Desarrollo de Software',              '2022-03-01',  6),
    ('26874135', 'Ingeniería en Sistemas de Información', 'Sistemas Operativos',                 '2019-03-01',  7),
    ('34215789', 'Ingeniería en Sistemas de Información', 'Sistemas Operativos',                 '2025-03-01',  4),
    -- Sistemas, 4.º año
    ('31024587', 'Ingeniería en Sistemas de Información', 'Redes de Datos',                      '2020-03-01',  6),
    ('23698741', 'Ingeniería en Sistemas de Información', 'Redes de Datos',                      '2026-03-01',  1),
    ('27845963', 'Ingeniería en Sistemas de Información', 'Administración de Sistemas de Información', '2021-03-01', 5),
    ('29458712', 'Ingeniería en Sistemas de Información', 'Simulación',                          '2022-03-01',  4),
    ('31589647', 'Ingeniería en Sistemas de Información', 'Ingeniería y Calidad de Software',    '2020-03-01',  8),
    ('27456123', 'Ingeniería en Sistemas de Información', 'Ingeniería y Calidad de Software',    '2025-03-01',  3),
    ('24519873', 'Ingeniería en Sistemas de Información', 'Investigación Operativa',             '2021-03-01',  5),
    ('26541298', 'Ingeniería en Sistemas de Información', 'Investigación Operativa',             '2024-03-01',  3),
    -- Sistemas, 5.º año
    ('32654781', 'Ingeniería en Sistemas de Información', 'Inteligencia Artificial',             '2022-03-01',  6),
    ('29874512', 'Ingeniería en Sistemas de Información', 'Inteligencia Artificial',             '2026-03-01',  2),
    ('32478156', 'Ingeniería en Sistemas de Información', 'Proyecto Final',                      '2020-03-01',  7),
    ('30789654', 'Ingeniería en Sistemas de Información', 'Proyecto Final',                      '2023-03-01',  4),
    ('34215789', 'Ingeniería en Sistemas de Información', 'Ciencia de Datos',                    '2024-03-01',  5),
    ('27456123', 'Ingeniería en Sistemas de Información', 'Ciencia de Datos',                    '2025-03-01',  2),
    ('28457136', 'Ingeniería en Sistemas de Información', 'Seguridad en los Sistemas',           '2023-03-01',  4),
    -- Industrial
    ('30112458', 'Ingeniería Industrial', 'Análisis Matemático I',         '2020-03-01', 6),
    ('24519873', 'Ingeniería Industrial', 'Análisis Matemático I',         '2023-03-01', 3),
    ('31589647', 'Ingeniería Industrial', 'Química General',               '2021-03-01', 5),
    ('32478156', 'Ingeniería Industrial', 'Álgebra y Geometría Analítica', '2022-03-01', 4),
    ('25963147', 'Ingeniería Industrial', 'Física II',                     '2021-03-01', 4),
    ('26874135', 'Ingeniería Industrial', 'Termodinámica y Máquinas Térmicas', '2022-03-01', 3),
    ('26541298', 'Ingeniería Industrial', 'Investigación Operativa',       '2020-03-01', 4),
    ('27159348', 'Ingeniería Industrial', 'Investigación Operativa',       '2025-03-01', 2),
    ('30789654', 'Ingeniería Industrial', 'Estudio del Trabajo (Integradora)', '2021-03-01', 5),
    -- Civil
    ('30112458', 'Ingeniería Civil', 'Análisis Matemático I',         '2022-03-01', 4),
    ('33147852', 'Ingeniería Civil', 'Álgebra y Geometría Analítica', '2022-03-01', 3),
    ('31589647', 'Ingeniería Civil', 'Química General',               '2023-03-01', 2),
    ('25963147', 'Ingeniería Civil', 'Física II',                     '2023-03-01', 3),
    ('28457136', 'Ingeniería Civil', 'Estabilidad',                   '2021-03-01', 3),
    ('31024587', 'Ingeniería Civil', 'Tecnología del Hormigón',       '2022-03-01', 3),
    -- Eléctrica
    ('30112458', 'Ingeniería Eléctrica', 'Análisis Matemático I',               '2021-03-01', 3),
    ('25963147', 'Ingeniería Eléctrica', 'Física II',                           '2022-03-01', 4),
    ('31024587', 'Ingeniería Eléctrica', 'Electrotecnia I',                     '2020-03-01', 5),
    ('26874135', 'Ingeniería Eléctrica', 'Máquinas Eléctricas I (Integradora)', '2023-03-01', 2),
    -- Mecánica
    ('30112458', 'Ingeniería Mecánica', 'Análisis Matemático I',   '2021-03-01', 4),
    ('28457136', 'Ingeniería Mecánica', 'Estabilidad I',           '2022-03-01', 3),
    ('27159348', 'Ingeniería Mecánica', 'Mecánica Racional',       '2020-03-01', 5),
    ('30789654', 'Ingeniería Mecánica', 'Organización Industrial', '2023-03-01', 3);

CREATE TEMP TABLE demo_asig_cm ON COMMIT DROP AS
SELECT d.dni, cm.id AS id_cm, c.id AS id_carrera, d.opiniones
FROM demo_asignacion d
JOIN carrera c ON c.nombre = d.carrera AND c.estado = 'ACTIVO'
JOIN materia m ON m.nombre = d.materia AND m.estado = 'ACTIVO'
JOIN carrera_materia cm ON cm.id_carrera = c.id AND cm.id_materia = m.id;

INSERT INTO asignacion_docente (dni_docente, id_carrera_materia, fecha_alta, fecha_baja, estado)
SELECT d.dni, cm.id, d.alta, NULL, 'ACTIVO'
FROM demo_asignacion d
JOIN carrera c ON c.nombre = d.carrera AND c.estado = 'ACTIVO'
JOIN materia m ON m.nombre = d.materia AND m.estado = 'ACTIVO'
JOIN carrera_materia cm ON cm.id_carrera = c.id AND cm.id_materia = m.id;

-- ---------- Opiniones: para cada asignación, los primeros N alumnos nuevos con cuenta activa de esa
-- carrera en un orden pseudoaleatorio fijo (md5). Fechas entre marzo de 2025 y noviembre de 2026.
INSERT INTO opinion (legajo_alumno, dni_docente, id_carrera_materia, fecha_registro)
SELECT legajo, dni, id_cm, fecha
FROM (
    SELECT al.legajo, a.dni, a.id_cm, a.opiniones,
           TIMESTAMP '2025-03-10 08:00'
             + ((abs(hashtext(al.legajo || '-' || a.dni || '-' || a.id_cm)) % 620) * INTERVAL '1 day')
             + ((abs(hashtext(a.dni || '-' || al.legajo)) % 780) * INTERVAL '1 minute') AS fecha,
           row_number() OVER (PARTITION BY a.dni, a.id_cm ORDER BY md5(al.legajo || '-' || a.dni || '-' || a.id_cm)) AS orden
    FROM demo_asig_cm a
    JOIN alumno_carrera ac ON ac.id_carrera = a.id_carrera
    JOIN alumno al ON al.legajo = ac.legajo_alumno AND al.legajo > 26000 AND al.estado_cuenta = 'ACTIVA'
) elegidos
WHERE orden <= opiniones;

-- Respuestas: cada puntaje es la calidad del docente ± hasta 1,2 puntos; "¿Fue tu profesor?" sí en
-- 8 de cada 10; "¿Lo recomendarías?" sí cuando la impresión general del alumno es de 3,3 o más.
INSERT INTO respuesta (id_opinion, id_pregunta, valor_aranias, valor_si_no)
SELECT o.id, p.id,
       CASE WHEN p.tipo = 'PUNTUACION' THEN
           greatest(1, least(5, round(dd.calidad + ((abs(hashtext(o.id || '-' || p.orden)) % 25) - 12) / 10.0)))::SMALLINT
       END,
       CASE p.orden
           WHEN 1 THEN abs(hashtext('fue-' || o.id)) % 10 < 8
           WHEN 7 THEN dd.calidad + ((abs(hashtext('rec-' || o.id)) % 21) - 10) / 10.0 >= 3.3
       END
FROM opinion o
JOIN demo_docente dd ON dd.dni = o.dni_docente
JOIN pregunta p ON TRUE
WHERE o.legajo_alumno > 26000;

-- ---------- Camila suma dos materias en curso con docentes ya opinados
INSERT INTO materia_en_curso (legajo_alumno, id_carrera_materia, fecha_registro)
SELECT 24817, cm.id, DATE '2026-03-10'
FROM carrera c
JOIN carrera_materia cm ON cm.id_carrera = c.id
JOIN materia m ON m.id = cm.id_materia
WHERE c.nombre = 'Ingeniería en Sistemas de Información' AND c.estado = 'ACTIVO'
  AND m.nombre IN ('Desarrollo de Software', 'Sistemas Operativos')
ON CONFLICT DO NOTHING;

COMMIT;
