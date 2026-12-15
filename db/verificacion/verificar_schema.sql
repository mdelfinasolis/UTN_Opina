-- =====================================================================================
-- Verificación estructural: compara el esquema real con lo que define el DER (hojas 1 y 2).
-- Uso: psql -U utn_opina -d utn_opina -f db/verificacion/verificar_schema.sql
-- Cada sección lista las DIFERENCIAS: si el esquema coincide con el DER, todas quedan vacías
-- y el resumen final muestra "OK" en cada fila.
-- =====================================================================================
\pset footer off
BEGIN;

-- ---------- Lo que dice el DER ----------
CREATE TEMP TABLE der_columna (tabla text, columna text, tipo text, nulable boolean, serial boolean DEFAULT false) ON COMMIT DROP;
INSERT INTO der_columna (tabla, columna, tipo, nulable, serial) VALUES
 ('carrera','id','integer',false,true), ('carrera','nombre','character varying(150)',false,false), ('carrera','estado','character varying(8)',false,false),
 ('materia','id','integer',false,true), ('materia','nombre','character varying(150)',false,false), ('materia','descripcion','character varying(500)',true,false), ('materia','estado','character varying(8)',false,false),
 ('docente','dni','character(8)',false,false), ('docente','nombre','character varying(100)',false,false), ('docente','apellido','character varying(100)',false,false), ('docente','estado','character varying(8)',false,false),
 ('alumno','legajo','integer',false,false), ('alumno','dni','character(8)',false,false), ('alumno','nombre','character varying(100)',false,false), ('alumno','apellido','character varying(100)',false,false),
 ('alumno','correo_institucional','character varying(100)',false,false), ('alumno','contrasena_hash','character varying(255)',true,false), ('alumno','estado','character varying(8)',false,false), ('alumno','estado_cuenta','character varying(20)',false,false),
 ('administrador','id','integer',false,true), ('administrador','nombre_usuario','character varying(50)',false,false), ('administrador','contrasena_hash','character varying(255)',false,false), ('administrador','primer_ingreso','boolean',false,false),
 ('pregunta','id','integer',false,true), ('pregunta','orden','smallint',false,false), ('pregunta','texto','character varying(255)',false,false), ('pregunta','tipo','character varying(10)',false,false), ('pregunta','caracteristica','character varying(60)',true,false),
 ('carrera_materia','id','integer',false,true), ('carrera_materia','id_carrera','integer',false,false), ('carrera_materia','id_materia','integer',false,false), ('carrera_materia','anio_plan','smallint',false,false),
 ('alumno_carrera','legajo_alumno','integer',false,false), ('alumno_carrera','id_carrera','integer',false,false),
 ('asignacion_docente','id','integer',false,true), ('asignacion_docente','dni_docente','character(8)',false,false), ('asignacion_docente','id_carrera_materia','integer',false,false),
 ('asignacion_docente','fecha_alta','date',false,false), ('asignacion_docente','fecha_baja','date',true,false), ('asignacion_docente','estado','character varying(8)',false,false),
 ('materia_en_curso','id','integer',false,true), ('materia_en_curso','legajo_alumno','integer',false,false), ('materia_en_curso','id_carrera_materia','integer',false,false), ('materia_en_curso','fecha_registro','date',false,false),
 ('opinion','id','integer',false,true), ('opinion','legajo_alumno','integer',false,false), ('opinion','dni_docente','character(8)',false,false), ('opinion','id_carrera_materia','integer',false,false),
 ('opinion','fecha_registro','timestamp without time zone',false,false), ('opinion','fecha_modificacion','timestamp without time zone',true,false),
 ('respuesta','id','integer',false,true), ('respuesta','id_opinion','integer',false,false), ('respuesta','id_pregunta','integer',false,false), ('respuesta','valor_aranias','smallint',true,false), ('respuesta','valor_si_no','boolean',true,false),
 ('token_un_solo_uso','id','integer',false,true), ('token_un_solo_uso','legajo_alumno','integer',false,false), ('token_un_solo_uso','tipo','character varying(20)',false,false), ('token_un_solo_uso','valor','character varying(64)',false,false),
 ('token_un_solo_uso','fecha_emision','timestamp without time zone',false,false), ('token_un_solo_uso','fecha_vencimiento','timestamp without time zone',false,false), ('token_un_solo_uso','usado','boolean',false,false);

CREATE TEMP TABLE der_pk (tabla text, columnas text) ON COMMIT DROP;
INSERT INTO der_pk VALUES ('carrera','id'),('materia','id'),('docente','dni'),('alumno','legajo'),('administrador','id'),('pregunta','id'),
 ('carrera_materia','id'),('alumno_carrera','legajo_alumno,id_carrera'),('asignacion_docente','id'),('materia_en_curso','id'),('opinion','id'),('respuesta','id'),('token_un_solo_uso','id');

CREATE TEMP TABLE der_fk (tabla text, columna text, referencia text) ON COMMIT DROP;
INSERT INTO der_fk VALUES
 ('carrera_materia','id_carrera','carrera.id'), ('carrera_materia','id_materia','materia.id'),
 ('alumno_carrera','legajo_alumno','alumno.legajo'), ('alumno_carrera','id_carrera','carrera.id'),
 ('asignacion_docente','dni_docente','docente.dni'), ('asignacion_docente','id_carrera_materia','carrera_materia.id'),
 ('materia_en_curso','legajo_alumno','alumno.legajo'), ('materia_en_curso','id_carrera_materia','carrera_materia.id'),
 ('opinion','legajo_alumno','alumno.legajo'), ('opinion','dni_docente','docente.dni'), ('opinion','id_carrera_materia','carrera_materia.id'),
 ('respuesta','id_opinion','opinion.id'), ('respuesta','id_pregunta','pregunta.id'),
 ('token_un_solo_uso','legajo_alumno','alumno.legajo');

CREATE TEMP TABLE der_unique (tabla text, columnas text) ON COMMIT DROP;
INSERT INTO der_unique VALUES ('alumno','dni'),('alumno','correo_institucional'),('administrador','nombre_usuario'),('pregunta','orden'),
 ('carrera_materia','id_carrera,id_materia'),('materia_en_curso','legajo_alumno,id_carrera_materia'),
 ('opinion','legajo_alumno,dni_docente,id_carrera_materia'),('respuesta','id_opinion,id_pregunta'),('token_un_solo_uso','valor');

CREATE TEMP TABLE der_indice_parcial (tabla text, columnas text, condicion text) ON COMMIT DROP;
INSERT INTO der_indice_parcial VALUES ('carrera','nombre','estado = ''ACTIVO'''),('materia','nombre','estado = ''ACTIVO'''),
 ('asignacion_docente','dni_docente,id_carrera_materia','estado = ''ACTIVO''');

-- Restricciones CHECK de la hoja 2: tabla y columnas que controla cada una.
CREATE TEMP TABLE der_check (tabla text, columnas text) ON COMMIT DROP;
INSERT INTO der_check VALUES
 ('alumno','legajo'),('alumno','dni'),('alumno','correo_institucional'),('alumno','estado'),('alumno','estado_cuenta'),('alumno','contrasena_hash,estado_cuenta'),
 ('carrera','estado'),('materia','estado'),('docente','dni'),('docente','estado'),
 ('carrera_materia','anio_plan'),('asignacion_docente','estado'),('asignacion_docente','estado,fecha_baja'),
 ('respuesta','valor_aranias,valor_si_no'),('respuesta','valor_aranias'),
 ('pregunta','tipo'),('pregunta','orden'),
 ('token_un_solo_uso','tipo'),('token_un_solo_uso','fecha_emision,fecha_vencimiento');

-- ---------- Lo que hay en la base ----------
CREATE TEMP VIEW real_columna AS
SELECT c.relname AS tabla, a.attname AS columna, format_type(a.atttypid, a.atttypmod) AS tipo, NOT a.attnotnull AS nulable,
       coalesce(pg_get_expr(d.adbin, d.adrelid), '') LIKE 'nextval(%' AS serial
FROM pg_attribute a JOIN pg_class c ON c.oid = a.attrelid JOIN pg_namespace n ON n.oid = c.relnamespace
LEFT JOIN pg_attrdef d ON d.adrelid = a.attrelid AND d.adnum = a.attnum
WHERE n.nspname = 'public' AND c.relkind = 'r' AND a.attnum > 0 AND NOT a.attisdropped;

CREATE TEMP VIEW real_restriccion AS
SELECT c.relname AS tabla, con.contype AS tipo,
       (SELECT string_agg(a.attname, ',' ORDER BY a.attname) FROM unnest(con.conkey) k JOIN pg_attribute a ON a.attrelid = con.conrelid AND a.attnum = k) AS columnas,
       CASE WHEN con.contype = 'f' THEN (SELECT r.relname || '.' || a.attname FROM pg_class r JOIN pg_attribute a ON a.attrelid = r.oid AND a.attnum = con.confkey[1] WHERE r.oid = con.confrelid) END AS referencia
FROM pg_constraint con JOIN pg_class c ON c.oid = con.conrelid JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'public';

CREATE TEMP VIEW real_indice_parcial AS
SELECT t.relname AS tabla,
       (SELECT string_agg(a.attname, ',' ORDER BY a.attname) FROM unnest(i.indkey) k JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = k) AS columnas,
       regexp_replace(pg_get_expr(i.indpred, i.indrelid), '\(|\)|::text|::character varying', '', 'g') AS condicion,
       i.indisunique AS unico
FROM pg_index i JOIN pg_class t ON t.oid = i.indrelid JOIN pg_namespace n ON n.oid = t.relnamespace
WHERE n.nspname = 'public' AND i.indpred IS NOT NULL;

-- Normaliza el orden de columnas de las listas esperadas.
CREATE TEMP VIEW der_pk_n AS SELECT tabla, (SELECT string_agg(x, ',' ORDER BY x) FROM unnest(string_to_array(columnas, ',')) x) AS columnas FROM der_pk;
CREATE TEMP VIEW der_unique_n AS SELECT tabla, (SELECT string_agg(x, ',' ORDER BY x) FROM unnest(string_to_array(columnas, ',')) x) AS columnas FROM der_unique;
CREATE TEMP VIEW der_check_n AS SELECT tabla, (SELECT string_agg(x, ',' ORDER BY x) FROM unnest(string_to_array(columnas, ',')) x) AS columnas FROM der_check;
CREATE TEMP VIEW der_indice_n AS SELECT tabla, (SELECT string_agg(x, ',' ORDER BY x) FROM unnest(string_to_array(columnas, ',')) x) AS columnas, condicion FROM der_indice_parcial;

\echo '== 1. Tablas: el DER tiene 13 =='
SELECT count(*) AS tablas_en_la_base FROM pg_tables WHERE schemaname = 'public';

\echo '== 2. Columnas que difieren (nombre, tipo, nulabilidad o SERIAL) =='
(SELECT 'falta o difiere en la base' AS diferencia, * FROM der_columna EXCEPT SELECT 'falta o difiere en la base', * FROM real_columna)
UNION ALL
(SELECT 'sobra en la base', * FROM real_columna EXCEPT SELECT 'sobra en la base', * FROM der_columna)
ORDER BY 2, 3;

\echo '== 3. Claves primarias que difieren =='
(SELECT 'falta' AS diferencia, * FROM der_pk_n EXCEPT SELECT 'falta', tabla, columnas FROM real_restriccion WHERE tipo = 'p')
UNION ALL (SELECT 'sobra', tabla, columnas FROM real_restriccion WHERE tipo = 'p' EXCEPT SELECT 'sobra', * FROM der_pk_n);

\echo '== 4. Claves foráneas que difieren =='
(SELECT 'falta' AS diferencia, * FROM der_fk EXCEPT SELECT 'falta', tabla, columnas, referencia FROM real_restriccion WHERE tipo = 'f')
UNION ALL (SELECT 'sobra', tabla, columnas, referencia FROM real_restriccion WHERE tipo = 'f' EXCEPT SELECT 'sobra', * FROM der_fk);

\echo '== 5. Restricciones UNIQUE que difieren =='
(SELECT 'falta' AS diferencia, * FROM der_unique_n EXCEPT SELECT 'falta', tabla, columnas FROM real_restriccion WHERE tipo = 'u')
UNION ALL (SELECT 'sobra', tabla, columnas FROM real_restriccion WHERE tipo = 'u' EXCEPT SELECT 'sobra', * FROM der_unique_n);

\echo '== 6. Índices únicos parciales que difieren =='
(SELECT 'falta' AS diferencia, * FROM der_indice_n EXCEPT SELECT 'falta', tabla, columnas, condicion FROM real_indice_parcial WHERE unico)
UNION ALL (SELECT 'sobra', tabla, columnas, condicion FROM real_indice_parcial EXCEPT SELECT 'sobra', * FROM der_indice_n);

\echo '== 7. Restricciones CHECK que difieren (por tabla y columnas controladas) =='
(SELECT 'falta' AS diferencia, * FROM der_check_n EXCEPT SELECT 'falta', tabla, columnas FROM real_restriccion WHERE tipo = 'c')
UNION ALL (SELECT 'sobra', tabla, columnas FROM real_restriccion WHERE tipo = 'c' EXCEPT SELECT 'sobra', * FROM der_check_n);

\echo '== Resumen =='
SELECT 'tablas' AS elemento, (SELECT count(*) FROM pg_tables WHERE schemaname = 'public') AS en_base, 13::bigint AS en_der
UNION ALL SELECT 'columnas', (SELECT count(*) FROM real_columna), (SELECT count(*) FROM der_columna)
UNION ALL SELECT 'claves primarias', (SELECT count(*) FROM real_restriccion WHERE tipo = 'p'), (SELECT count(*) FROM der_pk)
UNION ALL SELECT 'claves foráneas', (SELECT count(*) FROM real_restriccion WHERE tipo = 'f'), (SELECT count(*) FROM der_fk)
UNION ALL SELECT 'unique', (SELECT count(*) FROM real_restriccion WHERE tipo = 'u'), (SELECT count(*) FROM der_unique)
UNION ALL SELECT 'índices únicos parciales', (SELECT count(*) FROM real_indice_parcial WHERE unico), (SELECT count(*) FROM der_indice_parcial)
UNION ALL SELECT 'check', (SELECT count(*) FROM real_restriccion WHERE tipo = 'c'), (SELECT count(*) FROM der_check);

ROLLBACK;
