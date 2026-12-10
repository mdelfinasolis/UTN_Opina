-- =====================================================================================
-- UTN Opina - Esquema de la base de datos (PostgreSQL 16)
-- Fuente: UTN_Opina_DER.pdf, hoja 1 (modelo lógico) y hoja 2 (restricciones de integridad).
-- Las 13 tablas, columnas, tipos, claves y restricciones se transcriben del DER sin cambios.
-- =====================================================================================

-- Se permite re-ejecutar el script en una base de desarrollo.
SET client_min_messages = warning;
DROP TABLE IF EXISTS respuesta, opinion, materia_en_curso, asignacion_docente, token_un_solo_uso,
    alumno_carrera, carrera_materia, pregunta, administrador, alumno, docente, materia, carrera CASCADE;

-- -------------------------------------------------------------------------------------
-- carrera
-- -------------------------------------------------------------------------------------
CREATE TABLE carrera (
    id      SERIAL       PRIMARY KEY,
    nombre  VARCHAR(150) NOT NULL,
    estado  VARCHAR(8)   NOT NULL,
    CONSTRAINT ck_carrera_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);
-- El nombre no se repite entre las carreras activas (RF20, RF21).
CREATE UNIQUE INDEX ux_carrera_nombre_activa ON carrera (nombre) WHERE estado = 'ACTIVO';

-- -------------------------------------------------------------------------------------
-- materia
-- -------------------------------------------------------------------------------------
CREATE TABLE materia (
    id           SERIAL       PRIMARY KEY,
    nombre       VARCHAR(150) NOT NULL,
    descripcion  VARCHAR(500) NULL,
    estado       VARCHAR(8)   NOT NULL,
    CONSTRAINT ck_materia_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);
-- El nombre no se repite entre las materias activas (RF24, RF25).
CREATE UNIQUE INDEX ux_materia_nombre_activa ON materia (nombre) WHERE estado = 'ACTIVO';

-- -------------------------------------------------------------------------------------
-- docente (PK dni)
-- -------------------------------------------------------------------------------------
CREATE TABLE docente (
    dni       CHAR(8)      PRIMARY KEY,
    nombre    VARCHAR(100) NOT NULL,
    apellido  VARCHAR(100) NOT NULL,
    estado    VARCHAR(8)   NOT NULL,
    CONSTRAINT ck_docente_dni    CHECK (dni ~ '^[0-9]{8}$'),
    CONSTRAINT ck_docente_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);

-- -------------------------------------------------------------------------------------
-- alumno (PK legajo)
-- -------------------------------------------------------------------------------------
CREATE TABLE alumno (
    legajo                INTEGER      PRIMARY KEY,
    dni                   CHAR(8)      NOT NULL,
    nombre                VARCHAR(100) NOT NULL,
    apellido              VARCHAR(100) NOT NULL,
    correo_institucional  VARCHAR(100) NOT NULL,
    contrasena_hash       VARCHAR(255) NULL,
    estado                VARCHAR(8)   NOT NULL,
    estado_cuenta         VARCHAR(20)  NOT NULL,
    CONSTRAINT uq_alumno_dni            UNIQUE (dni),
    CONSTRAINT uq_alumno_correo         UNIQUE (correo_institucional),
    CONSTRAINT ck_alumno_legajo         CHECK (legajo BETWEEN 1 AND 99999),
    CONSTRAINT ck_alumno_dni            CHECK (dni ~ '^[0-9]{8}$'),
    CONSTRAINT ck_alumno_correo         CHECK (correo_institucional LIKE '%@frsf.utn.edu.ar'),
    CONSTRAINT ck_alumno_estado         CHECK (estado IN ('ACTIVO', 'INACTIVO')),
    CONSTRAINT ck_alumno_estado_cuenta  CHECK (estado_cuenta IN ('PENDIENTE_ACTIVACION', 'ACTIVA')),
    -- La cuenta activa siempre tiene contraseña registrada (RNF02, RF02).
    CONSTRAINT ck_alumno_hash_cuenta_activa CHECK (estado_cuenta <> 'ACTIVA' OR contrasena_hash IS NOT NULL)
);

-- -------------------------------------------------------------------------------------
-- administrador
-- -------------------------------------------------------------------------------------
CREATE TABLE administrador (
    id               SERIAL       PRIMARY KEY,
    nombre_usuario   VARCHAR(50)  NOT NULL,
    contrasena_hash  VARCHAR(255) NOT NULL,
    primer_ingreso   BOOLEAN      NOT NULL,
    CONSTRAINT uq_administrador_nombre_usuario UNIQUE (nombre_usuario)
);

-- -------------------------------------------------------------------------------------
-- pregunta (se precargan las 7 preguntas del cuestionario)
-- -------------------------------------------------------------------------------------
CREATE TABLE pregunta (
    id              SERIAL       PRIMARY KEY,
    orden           SMALLINT     NOT NULL,
    texto           VARCHAR(255) NOT NULL,
    tipo            VARCHAR(10)  NOT NULL,
    caracteristica  VARCHAR(60)  NULL,
    CONSTRAINT uq_pregunta_orden UNIQUE (orden),
    CONSTRAINT ck_pregunta_orden CHECK (orden BETWEEN 1 AND 7),
    CONSTRAINT ck_pregunta_tipo  CHECK (tipo IN ('SI_NO', 'PUNTUACION'))
);

-- -------------------------------------------------------------------------------------
-- carrera_materia (asociación carrera-materia con el año del plan)
-- -------------------------------------------------------------------------------------
CREATE TABLE carrera_materia (
    id          SERIAL   PRIMARY KEY,
    id_carrera  INTEGER  NOT NULL REFERENCES carrera (id),
    id_materia  INTEGER  NOT NULL REFERENCES materia (id),
    anio_plan   SMALLINT NOT NULL,
    CONSTRAINT uq_carrera_materia      UNIQUE (id_carrera, id_materia),
    CONSTRAINT ck_carrera_materia_anio CHECK (anio_plan BETWEEN 1 AND 5)
);

-- -------------------------------------------------------------------------------------
-- alumno_carrera (PK compuesta). Todo alumno tiene al menos una carrera: se controla en el alta y la modificación.
-- -------------------------------------------------------------------------------------
CREATE TABLE alumno_carrera (
    legajo_alumno  INTEGER NOT NULL REFERENCES alumno (legajo),
    id_carrera     INTEGER NOT NULL REFERENCES carrera (id),
    PRIMARY KEY (legajo_alumno, id_carrera)
);

-- -------------------------------------------------------------------------------------
-- asignacion_docente
-- -------------------------------------------------------------------------------------
CREATE TABLE asignacion_docente (
    id                  SERIAL     PRIMARY KEY,
    dni_docente         CHAR(8)    NOT NULL REFERENCES docente (dni),
    id_carrera_materia  INTEGER    NOT NULL REFERENCES carrera_materia (id),
    fecha_alta          DATE       NOT NULL,
    fecha_baja          DATE       NULL,
    estado              VARCHAR(8) NOT NULL,
    CONSTRAINT ck_asignacion_estado CHECK (estado IN ('ACTIVO', 'INACTIVO')),
    -- fecha_baja es nula si y solo si la asignación está activa.
    CONSTRAINT ck_asignacion_fecha_baja CHECK ((fecha_baja IS NULL) = (estado = 'ACTIVO'))
);
-- Un docente no puede tener dos asignaciones activas a la misma materia y carrera (RF35, RF36).
CREATE UNIQUE INDEX ux_asignacion_activa ON asignacion_docente (dni_docente, id_carrera_materia)
    WHERE estado = 'ACTIVO';

-- -------------------------------------------------------------------------------------
-- materia_en_curso (única tabla con borrado físico: quitar materia o desactivar al alumno)
-- -------------------------------------------------------------------------------------
CREATE TABLE materia_en_curso (
    id                  SERIAL  PRIMARY KEY,
    legajo_alumno       INTEGER NOT NULL REFERENCES alumno (legajo),
    id_carrera_materia  INTEGER NOT NULL REFERENCES carrera_materia (id),
    fecha_registro      DATE    NOT NULL,
    CONSTRAINT uq_materia_en_curso UNIQUE (legajo_alumno, id_carrera_materia)
);

-- -------------------------------------------------------------------------------------
-- opinion: una sola opinión por alumno + docente + carrera-materia (RF11)
-- -------------------------------------------------------------------------------------
CREATE TABLE opinion (
    id                  SERIAL    PRIMARY KEY,
    legajo_alumno       INTEGER   NOT NULL REFERENCES alumno (legajo),
    dni_docente         CHAR(8)   NOT NULL REFERENCES docente (dni),
    id_carrera_materia  INTEGER   NOT NULL REFERENCES carrera_materia (id),
    fecha_registro      TIMESTAMP NOT NULL,
    fecha_modificacion  TIMESTAMP NULL,
    CONSTRAINT uq_opinion UNIQUE (legajo_alumno, dni_docente, id_carrera_materia)
);

-- -------------------------------------------------------------------------------------
-- respuesta: exactamente uno de valor_aranias / valor_si_no no nulo
-- -------------------------------------------------------------------------------------
CREATE TABLE respuesta (
    id             SERIAL   PRIMARY KEY,
    id_opinion     INTEGER  NOT NULL REFERENCES opinion (id),
    id_pregunta    INTEGER  NOT NULL REFERENCES pregunta (id),
    valor_aranias  SMALLINT NULL,
    valor_si_no    BOOLEAN  NULL,
    CONSTRAINT uq_respuesta       UNIQUE (id_opinion, id_pregunta),
    CONSTRAINT ck_respuesta_valor CHECK ((valor_aranias IS NULL) <> (valor_si_no IS NULL)),
    CONSTRAINT ck_respuesta_aranias CHECK (valor_aranias BETWEEN 1 AND 5)
);

-- -------------------------------------------------------------------------------------
-- token_un_solo_uso: código de verificación (CU01) y enlace de recuperación (CU03), vigencia 15 minutos (RNF04)
-- -------------------------------------------------------------------------------------
CREATE TABLE token_un_solo_uso (
    id                 SERIAL      PRIMARY KEY,
    legajo_alumno      INTEGER     NOT NULL REFERENCES alumno (legajo),
    tipo               VARCHAR(20) NOT NULL,
    valor              VARCHAR(64) NOT NULL,
    fecha_emision      TIMESTAMP   NOT NULL,
    fecha_vencimiento  TIMESTAMP   NOT NULL,
    usado              BOOLEAN     NOT NULL,
    CONSTRAINT uq_token_valor      UNIQUE (valor),
    CONSTRAINT ck_token_tipo       CHECK (tipo IN ('CODIGO_VERIFICACION', 'ENLACE_RECUPERACION')),
    CONSTRAINT ck_token_vencimiento CHECK (fecha_vencimiento = fecha_emision + INTERVAL '15 minutes')
);
