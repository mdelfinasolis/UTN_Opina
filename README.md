# UTN Opina

Sistema de opiniones anónimas sobre docentes de la UTN FRSF.

- `api/`: backend en Java 21 y Spring Boot 3.
- `frontend/`: Next.js con TypeScript.
- `db/`: scripts de PostgreSQL 16.
- `docs/`: diseño, prototipo y [plan de implementación](docs/PLAN.md).

> Este README se completa en la etapa 10 con la ejecución completa, los tests, los usuarios de prueba, Swagger y la tabla de endpoints por CU.

## Requisitos

- Docker y Docker Compose
- JDK 21 o superior (el proyecto compila con `release 21`)
- Node.js 20 o superior

Maven no hace falta: se usa el wrapper `api/mvnw`.

## Base de datos y correo (entorno de desarrollo)

`docker-compose.dev.yml` levanta dos servicios:

| Servicio | Contenedor | Puertos | Uso |
|---|---|---|---|
| PostgreSQL 16 | `utn-opina-db` | 5432 | Base `utn_opina`, usuario `utn_opina`, contraseña `utn_opina_dev` (configurable en `.env`, ver `.env.example`) |
| Mailpit | `utn-opina-mailpit` | 1025 (SMTP), 8025 (web) | Recibe los correos que envía la API. Se ven en http://localhost:8025 |

```bash
docker compose -f docker-compose.dev.yml up -d
```

Hay dos formas de cargar `db/schema.sql` y `db/seed.sql`. `seed.sql` crece con cada etapa y queda completo en la etapa 10.

### Opción 1: carga automática con docker-compose

La carpeta `db/` se monta en `/docker-entrypoint-initdb.d`, así que PostgreSQL ejecuta `schema.sql` y después `seed.sql` (en orden alfabético).

**Esto corre solo cuando se crea el volumen**, es decir, la primera vez que se levanta el contenedor. Si el volumen `db-data` ya existe, los scripts no se vuelven a ejecutar aunque hayan cambiado.

Para borrar la base y volver a cargarla desde cero:

```bash
docker compose -f docker-compose.dev.yml down -v
docker compose -f docker-compose.dev.yml up -d
```

`down -v` elimina el volumen con todos los datos.

### Opción 2: carga manual con `psql`

Sirve para recargar la base sin borrar el volumen, o para usar un PostgreSQL propio. `schema.sql` empieza borrando las tablas, así que se puede ejecutar las veces que haga falta.

Con el contenedor levantado:

```bash
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/schema.sql
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/seed.sql
```

Con un `psql` instalado localmente:

```bash
psql -h localhost -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 -f db/schema.sql
psql -h localhost -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 -f db/seed.sql
```

Si se crea la base a mano en otro servidor, conviene usar la intercalación ICU en español. Sin ella, los listados alfabéticos ordenan mal las tildes y la ñ:

```sql
CREATE DATABASE utn_opina OWNER utn_opina TEMPLATE template0
  ENCODING 'UTF8' LOCALE_PROVIDER icu ICU_LOCALE 'es-AR' LOCALE 'C.UTF-8';
```

### Verificar el esquema contra el DER

```bash
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -q < db/verificacion/verificar_schema.sql
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -q < db/verificacion/probar_restricciones.sql
```

- El primer script lista las diferencias de columnas, tipos, nulabilidad, PK, FK, UNIQUE, CHECK e índices únicos parciales. Si el esquema coincide con el DER, todas las secciones quedan vacías.
- El segundo intenta violar cada restricción y muestra si la base la rechazó. Corre dentro de una transacción que se deshace, así que no deja datos.

Además, la API arranca con `spring.jpa.hibernate.ddl-auto=validate`: si el mapeo JPA no coincide con las tablas, no inicia.

## Backend

```bash
cd api
./mvnw spring-boot:run          # http://localhost:8080 (puerto configurable con SERVER_PORT)
./mvnw test                     # tests unitarios + reporte JaCoCo en target/site/jacoco
./mvnw test -Dtest=PersistenciaDAOJPAIT   # prueba de integración de los DAO (requiere la base levantada)
```

Variables de entorno de la API:

| Variable | Por defecto | Uso |
|---|---|---|
| `SERVER_PORT` | `8080` | puerto de la API |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | base de desarrollo | conexión a PostgreSQL |
| `MAIL_HOST`, `MAIL_PORT` | `localhost`, `1025` (Mailpit) | SMTP del correo institucional |
| `FRONTEND_URL` | `http://localhost:3000` | base del enlace de recuperación (CU03) |
| `ADMIN_USUARIO`, `ADMIN_CONTRASENA_INICIAL` | `admin.opina`, `Inicial2026` | administrador que se crea al iniciar si no existe ninguno (CU13) |
| `SESION_MINUTOS_INACTIVIDAD` | `30` | cierre de sesión por inactividad (RNF05) |

### Usuarios de prueba (`seed.sql`)

| Usuario | Contraseña | Situación |
|---|---|---|
| `admin.opina` | `Inicial2026` | administrador en su primer ingreso: debe cambiar la contraseña |
| 24817 Herrera, Camila | `Camila2026` | alumna activa con cuenta activa, dos carreras |
| 22964 Luna, Federico | `Federico2026` | alumno activo con cuenta activa |
| 23150 Domínguez, Tomás · 25003 Ibarra, Lucía · 24409 Sosa, Martina | — | cuenta pendiente de activación (para registrarse, CU01) |
| 21877 Quiroga, Nicolás | `Nicolas2026` | alumno **inactivo** (CU02 lo rechaza) |
| otros 10 alumnos (23410, 22781, 24125, …) | `Opina2026` | autores de las opiniones de ejemplo |

El encabezado de `seed.sql` resume las opiniones cargadas por docente, materia y carrera: hay docentes con más de 3, con justo 3 y con menos de 3, un docente inactivo, una asignación inactiva y carreras sin materias.

Los códigos de verificación y los enlaces de recuperación llegan a Mailpit: http://localhost:8025.

### Pruebas unitarias y cobertura

`./mvnw test` corre 328 pruebas (JUnit 5 + Mockito, sin base de datos) y deja el reporte de JaCoCo en `api/target/site/jacoco/index.html`:

| Capa | Pruebas | Qué verifican |
|---|---|---|
| `servicios.impl` | `Gestor*ImplTest`, `CalculadorValoracionTest`, `InicializadorAdministradorTest` | flujos principales y alternativos de cada CU con DAO simulados (`DAOFactory.establecerInstancia`) |
| `presentacion` | `ControladorAccesoTest`, `ControladorOpinionesTest`, `ControladorAdministracionTest` | contrato HTTP de los 38 CU con MockMvc: ruta, código (200/201/204/400/401/403/404/409/422/503), errores por campo y que el gestor reciba lo que corresponde |
| `presentacion` | `ManejadorGlobalExcepcionesTest`, `FiltroSesionTest` | traducción de cada excepción a su código y mensaje; sesión, rol e inactividad |
| `infraestructura` | importación (lectores CSV/XLSX, fábricas, importadores), correo, seguridad | formatos de archivo, plantillas de correo escapadas, hash y reglas de contraseña (RF02) |
| `dominio` | `RespuestaTest` | rango de arañas y Sí/No al registrar y modificar respuestas |

Cobertura de líneas: 82% en total. Los servicios clave (`GestorOpinionImpl`, `GestorCuentaImpl`, `ValidadorContrasena`, `GestorImportacionImpl`) están al 100% y `CalculadorValoracion` al 96%. Los DAO JPA se prueban contra PostgreSQL con `PersistenciaDAOJPAIT` (requiere la base levantada).

### Pruebas de punta a punta

```bash
API=http://localhost:8080/api bash pruebas/etapa3_acceso.sh      # CU01–CU06 y CU13 con sus flujos alternativos (recarga la base)
SESION_MINUTOS_INACTIVIDAD=1 ./mvnw spring-boot:run              # en api/, para probar RNF05 en un minuto
API=http://localhost:8080/api bash pruebas/etapa3_inactividad.sh
API=http://localhost:8080/api bash pruebas/etapa4_consulta.sh     # CU07 y CU08: mínimo de 3 opiniones, anonimato y comparación con el cálculo en SQL (recarga la base)
API=http://localhost:8080/api bash pruebas/etapa5_opiniones.sh    # CU09 a CU12: alta, duplicado, respuestas inválidas, modificación permitida y bloqueada (recarga la base)
API=http://localhost:8080/api bash pruebas/etapa6_admin.sh        # CU14 a CU35, CU37 y CU38: ABM del administrador con sus flujos alternativos (recarga la base)
API=http://localhost:8080/api bash pruebas/etapa7_importacion.sh  # CU36: CSV (coma y punto y coma), XLSX, filas rechazadas, columnas faltantes, más de 5 MB (recarga la base)
```

## Frontend

```bash
cd frontend
cp .env.example .env.local      # NEXT_PUBLIC_API_URL=http://localhost:8080/api
npm install
npm run dev                     # http://localhost:3000
npm run lint                    # ESLint (reglas de React y Next)
npm run build && npm start      # compilación de producción
npm run mensajes                # regenera lib/mensajes.ts desde Mensajes.java de la API
```

`NEXT_PUBLIC_API_URL` se fija al compilar. Si el frontend corre en otro origen que `http://localhost:3000`, hay que agregarlo a `CORS_ORIGENES` de la API (separados por coma).

| Ruta | Quién | CU |
|---|---|---|
| `/` | todos | CU02 Ingresar y CU01 Registrarse (código de verificación de 6 dígitos y contraseña) |
| `/restablecer`, `/restablecer/{enlace}` | alumno | CU03 Restablecer contraseña (el enlace llega a Mailpit) |
| `/opiniones`, `/opiniones/valoracion` | alumno | CU07 Consultar materias y CU08 Ver valoración del docente |
| `/cargar` | alumno | CU09 Registrar opinión y CU10 Verificar opinión existente |
| `/mis-opiniones`, `/mis-opiniones/{id}/modificar` | alumno | CU11 Consultar opiniones propias y CU12 Modificar opinión |
| `/usuario` | alumno | CU05 Ver perfil y CU06 Cambiar contraseña; "Salir" es CU04 |
| `/admin` | administrador | CU13 Ingresar como administrador (y el cambio de la contraseña inicial) |
| `/admin/alumnos` | administrador | CU14 a CU17 y CU38 |
| `/admin/carreras` · `/admin/materias` · `/admin/docentes` | administrador | CU18 a CU21 · CU22 a CU25 · CU26 a CU29 y CU37 |
| `/admin/asociaciones` | administrador | CU30 Asociar materia a carrera y CU31 Modificar asociación |
| `/admin/materias-en-curso` | administrador | CU32 Registrar y CU33 Quitar materia en curso |
| `/admin/asignaciones` | administrador | CU34 Asignar docente y CU35 Desactivar asignación |
| `/admin/importar` | administrador | CU36 Importar datos desde archivo (CSV o XLSX) |

La sesión vive en `sessionStorage` de la pestaña. Si la API responde 401 (sesión vencida por inactividad, RNF05, o cerrada por desactivación), el frontend vuelve al ingreso con el aviso correspondiente.

Prueba de la etapa 8 (los pedidos de las pantallas de CU30 a CU36, con CORS desde el origen del frontend):

```bash
API=http://localhost:8080/api ORIGEN=http://localhost:3000 node pruebas/etapa8_frontend.mjs
```
