-- =====================================================================================
-- Prueba de comportamiento: intenta violar cada restricción de la hoja 2 del DER y
-- comprueba que PostgreSQL la rechaza. Todo corre en una transacción que se deshace.
-- Uso: psql -U utn_opina -d utn_opina -f db/verificacion/probar_restricciones.sql
-- =====================================================================================
\pset footer off
BEGIN;

CREATE TEMP TABLE resultado (n serial, caso text, esperado text, obtenido text) ON COMMIT DROP;

-- Ejecuta una sentencia que debe fallar y registra si falló con la restricción esperada.
CREATE FUNCTION pg_temp.debe_fallar(caso text, restriccion text, sentencia text) RETURNS void AS $$
BEGIN
  BEGIN
    EXECUTE sentencia;
    INSERT INTO resultado (caso, esperado, obtenido) VALUES (caso, restriccion, 'ACEPTADA (error)');
  EXCEPTION WHEN integrity_constraint_violation OR check_violation OR unique_violation
                 OR foreign_key_violation OR not_null_violation THEN
    DECLARE nombre text;
    BEGIN
      GET STACKED DIAGNOSTICS nombre = CONSTRAINT_NAME;
      INSERT INTO resultado (caso, esperado, obtenido) VALUES (caso, restriccion, coalesce(nullif(nombre, ''), SQLERRM));
    END;
  END;
END $$ LANGUAGE plpgsql;

CREATE FUNCTION pg_temp.debe_aceptar(caso text, sentencia text) RETURNS void AS $$
BEGIN
  EXECUTE sentencia;
  INSERT INTO resultado (caso, esperado, obtenido) VALUES (caso, 'aceptada', 'aceptada');
EXCEPTION WHEN OTHERS THEN
  INSERT INTO resultado (caso, esperado, obtenido) VALUES (caso, 'aceptada', 'RECHAZADA: ' || SQLERRM);
END $$ LANGUAGE plpgsql;

-- Silencia la salida de los casos; el resultado se muestra al final.
\o /dev/null
-- Datos base válidos
INSERT INTO carrera (id, nombre, estado) VALUES (9001, 'Carrera prueba', 'ACTIVO');
INSERT INTO materia (id, nombre, estado) VALUES (9001, 'Materia prueba', 'ACTIVO');
INSERT INTO docente (dni, nombre, apellido, estado) VALUES ('99999999', 'Doc', 'Prueba', 'ACTIVO');
INSERT INTO alumno (legajo, dni, nombre, apellido, correo_institucional, estado, estado_cuenta)
  VALUES (99001, '88888888', 'Alu', 'Prueba', 'alu.prueba@frsf.utn.edu.ar', 'ACTIVO', 'PENDIENTE_ACTIVACION');
INSERT INTO carrera_materia (id, id_carrera, id_materia, anio_plan) VALUES (9001, 9001, 9001, 1);
INSERT INTO pregunta (id, orden, texto, tipo) VALUES (9001, 7, 'P', 'PUNTUACION') ON CONFLICT DO NOTHING;
INSERT INTO opinion (id, legajo_alumno, dni_docente, id_carrera_materia, fecha_registro) VALUES (9001, 99001, '99999999', 9001, now());
INSERT INTO asignacion_docente (id, dni_docente, id_carrera_materia, fecha_alta, estado) VALUES (9001, '99999999', 9001, current_date, 'ACTIVO');

-- alumno
SELECT pg_temp.debe_fallar('alumno: legajo 0', 'ck_alumno_legajo', $$INSERT INTO alumno VALUES (0,'11111111','a','b','x@frsf.utn.edu.ar',NULL,'ACTIVO','PENDIENTE_ACTIVACION')$$);
SELECT pg_temp.debe_fallar('alumno: legajo 100000', 'ck_alumno_legajo', $$INSERT INTO alumno VALUES (100000,'11111111','a','b','x@frsf.utn.edu.ar',NULL,'ACTIVO','PENDIENTE_ACTIVACION')$$);
SELECT pg_temp.debe_fallar('alumno: DNI con letras', 'ck_alumno_dni', $$INSERT INTO alumno VALUES (99002,'1234567A','a','b','x@frsf.utn.edu.ar',NULL,'ACTIVO','PENDIENTE_ACTIVACION')$$);
SELECT pg_temp.debe_fallar('alumno: correo no institucional', 'ck_alumno_correo', $$INSERT INTO alumno VALUES (99002,'11111111','a','b','x@gmail.com',NULL,'ACTIVO','PENDIENTE_ACTIVACION')$$);
SELECT pg_temp.debe_fallar('alumno: estado inválido', 'ck_alumno_estado', $$INSERT INTO alumno VALUES (99002,'11111111','a','b','x@frsf.utn.edu.ar',NULL,'BORRADO','PENDIENTE_ACTIVACION')$$);
SELECT pg_temp.debe_fallar('alumno: estado_cuenta inválido', 'ck_alumno_estado_cuenta', $$INSERT INTO alumno VALUES (99002,'11111111','a','b','x@frsf.utn.edu.ar',NULL,'ACTIVO','BLOQUEADA')$$);
SELECT pg_temp.debe_fallar('alumno: cuenta ACTIVA sin contraseña', 'ck_alumno_hash_cuenta_activa', $$INSERT INTO alumno VALUES (99002,'11111111','a','b','x@frsf.utn.edu.ar',NULL,'ACTIVO','ACTIVA')$$);
SELECT pg_temp.debe_fallar('alumno: DNI repetido', 'uq_alumno_dni', $$INSERT INTO alumno VALUES (99002,'88888888','a','b','x@frsf.utn.edu.ar',NULL,'ACTIVO','PENDIENTE_ACTIVACION')$$);
SELECT pg_temp.debe_fallar('alumno: correo repetido', 'uq_alumno_correo', $$INSERT INTO alumno VALUES (99002,'11111111','a','b','alu.prueba@frsf.utn.edu.ar',NULL,'ACTIVO','PENDIENTE_ACTIVACION')$$);

-- carrera / materia: nombre único solo entre activas
SELECT pg_temp.debe_fallar('carrera: nombre repetido entre activas', 'ux_carrera_nombre_activa', $$INSERT INTO carrera (nombre, estado) VALUES ('Carrera prueba','ACTIVO')$$);
SELECT pg_temp.debe_aceptar('carrera: mismo nombre si la otra está INACTIVA', $$INSERT INTO carrera (nombre, estado) VALUES ('Carrera prueba','INACTIVO')$$);
SELECT pg_temp.debe_fallar('carrera: estado inválido', 'ck_carrera_estado', $$INSERT INTO carrera (nombre, estado) VALUES ('X','OTRO')$$);
SELECT pg_temp.debe_fallar('materia: nombre repetido entre activas', 'ux_materia_nombre_activa', $$INSERT INTO materia (nombre, estado) VALUES ('Materia prueba','ACTIVO')$$);
SELECT pg_temp.debe_aceptar('materia: mismo nombre si la otra está INACTIVA', $$INSERT INTO materia (nombre, estado) VALUES ('Materia prueba','INACTIVO')$$);
SELECT pg_temp.debe_fallar('materia: estado inválido', 'ck_materia_estado', $$INSERT INTO materia (nombre, estado) VALUES ('X','OTRO')$$);

-- docente
SELECT pg_temp.debe_fallar('docente: DNI de 7 dígitos', 'ck_docente_dni', $$INSERT INTO docente VALUES ('1234567','a','b','ACTIVO')$$);
SELECT pg_temp.debe_fallar('docente: estado inválido', 'ck_docente_estado', $$INSERT INTO docente VALUES ('12345678','a','b','OTRO')$$);

-- carrera_materia
SELECT pg_temp.debe_fallar('carrera_materia: año 0', 'ck_carrera_materia_anio', $$INSERT INTO carrera_materia (id_carrera,id_materia,anio_plan) VALUES (9001,9001,0)$$);
SELECT pg_temp.debe_fallar('carrera_materia: año 6', 'ck_carrera_materia_anio', $$INSERT INTO carrera_materia (id_carrera,id_materia,anio_plan) VALUES (9001,9001,6)$$);
SELECT pg_temp.debe_fallar('carrera_materia: par repetido', 'uq_carrera_materia', $$INSERT INTO carrera_materia (id_carrera,id_materia,anio_plan) VALUES (9001,9001,2)$$);
SELECT pg_temp.debe_fallar('carrera_materia: carrera inexistente', 'carrera_materia_id_carrera_fkey', $$INSERT INTO carrera_materia (id_carrera,id_materia,anio_plan) VALUES (-1,9001,2)$$);

-- asignacion_docente
SELECT pg_temp.debe_fallar('asignación: dos activas para el mismo docente y materia', 'ux_asignacion_activa', $$INSERT INTO asignacion_docente (dni_docente,id_carrera_materia,fecha_alta,estado) VALUES ('99999999',9001,current_date,'ACTIVO')$$);
SELECT pg_temp.debe_fallar('asignación: ACTIVO con fecha de baja', 'ck_asignacion_fecha_baja', $$INSERT INTO asignacion_docente (dni_docente,id_carrera_materia,fecha_alta,fecha_baja,estado) VALUES ('99999999',9001,current_date,current_date,'ACTIVO')$$);
SELECT pg_temp.debe_fallar('asignación: INACTIVO sin fecha de baja', 'ck_asignacion_fecha_baja', $$INSERT INTO asignacion_docente (dni_docente,id_carrera_materia,fecha_alta,estado) VALUES ('99999999',9001,current_date,'INACTIVO')$$);
SELECT pg_temp.debe_fallar('asignación: estado inválido', 'ck_asignacion_estado', $$INSERT INTO asignacion_docente (dni_docente,id_carrera_materia,fecha_alta,fecha_baja,estado) VALUES ('99999999',9001,current_date,current_date,'BAJA')$$);
SELECT pg_temp.debe_aceptar('asignación: histórica INACTIVA junto a la activa', $$INSERT INTO asignacion_docente (dni_docente,id_carrera_materia,fecha_alta,fecha_baja,estado) VALUES ('99999999',9001,current_date,current_date,'INACTIVO')$$);

-- materia_en_curso
INSERT INTO materia_en_curso (legajo_alumno, id_carrera_materia, fecha_registro) VALUES (99001, 9001, current_date);
SELECT pg_temp.debe_fallar('materia en curso: repetida', 'uq_materia_en_curso', $$INSERT INTO materia_en_curso (legajo_alumno,id_carrera_materia,fecha_registro) VALUES (99001,9001,current_date)$$);

-- opinion / respuesta
SELECT pg_temp.debe_fallar('opinión: segunda para la misma combinación', 'uq_opinion', $$INSERT INTO opinion (legajo_alumno,dni_docente,id_carrera_materia,fecha_registro) VALUES (99001,'99999999',9001,now())$$);
SELECT pg_temp.debe_fallar('respuesta: sin ningún valor', 'ck_respuesta_valor', $$INSERT INTO respuesta (id_opinion,id_pregunta) VALUES (9001,(SELECT id FROM pregunta WHERE orden=7))$$);
SELECT pg_temp.debe_fallar('respuesta: con los dos valores', 'ck_respuesta_valor', $$INSERT INTO respuesta (id_opinion,id_pregunta,valor_aranias,valor_si_no) VALUES (9001,(SELECT id FROM pregunta WHERE orden=7),3,true)$$);
SELECT pg_temp.debe_fallar('respuesta: 6 arañas', 'ck_respuesta_aranias', $$INSERT INTO respuesta (id_opinion,id_pregunta,valor_aranias) VALUES (9001,(SELECT id FROM pregunta WHERE orden=7),6)$$);
SELECT pg_temp.debe_aceptar('respuesta: 5 arañas', $$INSERT INTO respuesta (id_opinion,id_pregunta,valor_aranias) VALUES (9001,(SELECT id FROM pregunta WHERE orden=7),5)$$);
SELECT pg_temp.debe_fallar('respuesta: segunda para la misma pregunta', 'uq_respuesta', $$INSERT INTO respuesta (id_opinion,id_pregunta,valor_aranias) VALUES (9001,(SELECT id FROM pregunta WHERE orden=7),4)$$);

-- pregunta
SELECT pg_temp.debe_fallar('pregunta: orden 8', 'ck_pregunta_orden', $$INSERT INTO pregunta (orden,texto,tipo) VALUES (8,'x','SI_NO')$$);
SELECT pg_temp.debe_fallar('pregunta: tipo inválido', 'ck_pregunta_tipo', $$INSERT INTO pregunta (orden,texto,tipo) VALUES (1,'x','TEXTO')$$);

-- token_un_solo_uso
SELECT pg_temp.debe_fallar('token: tipo inválido', 'ck_token_tipo', $$INSERT INTO token_un_solo_uso (legajo_alumno,tipo,valor,fecha_emision,fecha_vencimiento,usado) VALUES (99001,'OTRO','a',now()::timestamp,now()::timestamp + interval '15 minutes',false)$$);
SELECT pg_temp.debe_fallar('token: vigencia de 30 minutos', 'ck_token_vencimiento', $$INSERT INTO token_un_solo_uso (legajo_alumno,tipo,valor,fecha_emision,fecha_vencimiento,usado) VALUES (99001,'CODIGO_VERIFICACION','a',now()::timestamp,now()::timestamp + interval '30 minutes',false)$$);
SELECT pg_temp.debe_aceptar('token: vigencia de 15 minutos', $$INSERT INTO token_un_solo_uso (legajo_alumno,tipo,valor,fecha_emision,fecha_vencimiento,usado) VALUES (99001,'CODIGO_VERIFICACION','123456',now()::timestamp,now()::timestamp + interval '15 minutes',false)$$);
SELECT pg_temp.debe_fallar('token: valor repetido', 'uq_token_valor', $$INSERT INTO token_un_solo_uso (legajo_alumno,tipo,valor,fecha_emision,fecha_vencimiento,usado) VALUES (99001,'CODIGO_VERIFICACION','123456',now()::timestamp,now()::timestamp + interval '15 minutes',false)$$);

\o
\echo '== Resultado por caso =='
SELECT n, caso, esperado, obtenido,
       CASE WHEN esperado = obtenido THEN 'OK' ELSE 'FALLA' END AS estado
FROM resultado ORDER BY n;

\echo '== Resumen =='
SELECT count(*) AS casos, count(*) FILTER (WHERE esperado = obtenido) AS ok,
       count(*) FILTER (WHERE esperado <> obtenido) AS fallas
FROM resultado;

ROLLBACK;
