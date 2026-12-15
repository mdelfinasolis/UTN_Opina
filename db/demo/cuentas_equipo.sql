-- Cuentas del equipo (opcional, no se carga en el arranque automático ni lo usan las pruebas de punta
-- a punta, que dependen de los literales admin.opina/Inicial2026 y de los 16 alumnos exactos del seed).
-- Se aplica a mano, después del seed:
--   docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/demo/cuentas_equipo.sql
--
--   jtrento                     · administrador (Proyecto2026ADMIN)
--   29958 Trento, Juana         · activa, cuenta activa (Proyecto2026ADMIN), Ingeniería en Sistemas de Información
--   29942 Solis, María Delfina  · activa, cuenta pendiente de activación (para registrarse, CU01), ISI
SET client_min_messages = warning;
BEGIN;

UPDATE administrador
SET nombre_usuario = 'jtrento',
    contrasena_hash = '$2a$12$eCjxIlY079Zz11YIbNQIk.pkEe1D/LfnRPREc89J7ui..ePpqZgDq',
    primer_ingreso = FALSE
WHERE nombre_usuario = 'admin.opina';

INSERT INTO alumno (legajo, dni, nombre, apellido, correo_institucional, contrasena_hash, estado, estado_cuenta) VALUES
    (29958, '47105012', 'Juana',         'Trento', 'jtrento@frsf.utn.edu.ar', '$2a$12$eCjxIlY079Zz11YIbNQIk.pkEe1D/LfnRPREc89J7ui..ePpqZgDq', 'ACTIVO', 'ACTIVA'),
    (29942, '46296828', 'María Delfina', 'Solis',  'msolis@frsf.utn.edu.ar',  NULL,                                                           'ACTIVO', 'PENDIENTE_ACTIVACION');

INSERT INTO alumno_carrera (legajo_alumno, id_carrera)
SELECT a.legajo, c.id
FROM (VALUES (29958, 'Ingeniería en Sistemas de Información'),
             (29942, 'Ingeniería en Sistemas de Información')) AS v(legajo, carrera)
JOIN alumno a ON a.legajo = v.legajo
JOIN carrera c ON c.nombre = v.carrera AND c.estado = 'ACTIVO';

COMMIT;
