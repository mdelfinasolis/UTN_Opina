# UTN Opina

Sistema de opiniones anónimas sobre docentes de la UTN FRSF.

- `api/`: backend en Java 21 y Spring Boot 3.
- `frontend/`: Next.js con TypeScript.
- `db/`: scripts de PostgreSQL 16.
- `docs/`: diseño aprobado (`docs/diseno/`), prototipo y [plan de implementación](docs/PLAN.md) con las decisiones tomadas.
- `pruebas/`: pruebas de punta a punta de cada etapa contra la API.
- `deploy/` y `docker-compose.yml`: despliegue de producción según el diagrama de despliegue.

**Arquitectura.** La API está organizada en capas, con la lógica independiente de la presentación:
- `presentacion`: controladores REST, filtro de sesión y manejo global de errores;
- `servicios`: interfaces `IGestor*` e implementaciones `servicios.impl`;
- `dominio`;
- persistencia con el patrón DAO: `GenericDAO` y `*DAOJPA`, creados por `DAOFactory` (Singleton);
- `infraestructura`: seguridad, correo (Adapter) e importación (Template Method, Strategy y Factory).

El frontend consume solo la API REST.

**Puesta en marcha rápida (desarrollo):**

```bash
docker compose -f docker-compose.dev.yml up -d        # PostgreSQL 16 con schema.sql y seed.sql, y Mailpit
cd api && ./mvnw spring-boot:run                       # API en http://localhost:8080 (Swagger: /swagger-ui.html)
cd frontend && cp .env.example .env.local && npm install && npm run dev   # http://localhost:3000
```

Para entrar: alumna `24817` / `Camila2026`, o administrador `admin.opina` / `Inicial2026` (pide cambiarla). Los correos llegan a http://localhost:8025.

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

Hay dos formas de cargar `db/schema.sql` y `db/seed.sql`. `seed.sql` tiene los datos de prueba de los 38 CU (alumnos, carreras, materias y docentes activos e inactivos, docentes con más y con menos de 3 opiniones).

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

### Datos de demostración (opcional)

Dos scripts opcionales completan la base para una demostración:

- `db/demo/planes_de_estudio.sql` carga los planes de estudio oficiales 2023 de la FRSF de las cinco ingenierías (Sistemas, Industrial, Civil, Eléctrica y Mecánica), con cada materia en su año. Agrega Ingeniería Mecánica, crea las materias que faltan y corrige el año de las asociaciones del seed que no coinciden con el plan. Los PDF de origen están en `plan de estudio/`. Las electivas no se cargan, porque cada plan solo indica sus horas. El sistema admite años del 1 al 5, así que el Proyecto Final de Civil, que el plan ubica en 6.º año, queda en 5.º.
- `db/demo/demo.sql` agrega datos inventados sobre esos planes: 18 docentes, 70 alumnos de las cinco carreras (legajos 26001 a 26070, contraseña `Opina2026`), asignaciones en casi todas las materias de Sistemas y en algunas de las otras carreras, y unas 260 opiniones con puntajes variados.

Se ejecutan después del seed, en este orden (`demo.sql` avisa si falta el primero):

```bash
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/demo/planes_de_estudio.sql
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -v ON_ERROR_STOP=1 < db/demo/demo.sql
```

No cambia los casos del seed: los alumnos, docentes y opiniones de `seed.sql` siguen igual, salvo que Camila suma Desarrollo de Software y Sistemas Operativos a sus materias en curso. Aun así, **las pruebas de punta a punta se corren solo con el seed**, porque están escritas sobre sus datos exactos. Por eso el archivo está en una subcarpeta y no se carga en el arranque automático. Para volver a los datos de prueba, se recargan `schema.sql` y `seed.sql`.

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

## Endpoints por caso de uso

Todas las rutas devuelven JSON y los errores llegan como `ErrorDTO` (`estado`, `mensaje` de la ficha y `errores` por campo). `/api/acceso/**` y el ingreso del administrador son públicos. Las rutas del alumno (`/api/consultas`, `/api/opiniones`, `/api/mis-opiniones`, `/api/perfil`) y las de `/api/admin/**` exigen `Authorization: Bearer <token>` del rol correspondiente. La documentación interactiva está en Swagger: http://localhost:8080/swagger-ui.html.

Códigos: 200 consulta, 201 alta, 204 modificación o baja, 400 formato (con `errores`), 401 credenciales o sesión vencida, 403 rol no habilitado, 404 inexistente, 409 duplicado, 422 regla de negocio o lista que termina el CU, 503 correo no disponible.

| CU | Método | Ruta | Operación |
|---|---|---|---|
| CU01 | POST | `/api/acceso/registro` | Registrarse: solicitar el código de verificación |
| CU01 | POST | `/api/acceso/registro/{legajo}/contrasena` | Registrarse: definir la contraseña y activar la cuenta |
| CU01 | POST | `/api/acceso/registro/{legajo}/verificacion` | Registrarse: verificar el código |
| CU02 | POST | `/api/acceso/ingreso` | Iniciar sesión como alumno |
| CU03 | POST | `/api/acceso/restablecimiento` | Restablecer contraseña: solicitar el enlace |
| CU03 | GET | `/api/acceso/restablecimiento/{enlace}` | Restablecer contraseña: validar el enlace |
| CU03 | POST | `/api/acceso/restablecimiento/{enlace}` | Restablecer contraseña: registrar la nueva contraseña |
| CU04 | POST | `/api/acceso/cierre` | Cerrar sesión (alumno o administrador) |
| CU05 | GET | `/api/perfil` | Consultar perfil |
| CU06 | PUT | `/api/perfil/contrasena` | Modificar contraseña |
| CU07 | GET | `/api/consultas/carreras` | Consultar materias: carreras |
| CU07 | GET | `/api/consultas/carreras/{idCarrera}/materias/{idMateria}/docentes` | Consultar materias: docentes de la materia |
| CU07 | GET | `/api/consultas/carreras/{idCarrera}/plan` | Consultar materias: plan de estudios de la carrera |
| CU08 | GET | `/api/consultas/carreras/{idCarrera}/materias/{idMateria}/docentes/{dniDocente}/valoracion` | Consultar valoración de docente |
| CU09 | POST | `/api/opiniones` | Registrar opinión |
| CU09 | GET | `/api/opiniones/docentes` | Registrar opinión: docentes de la materia |
| CU09 | GET | `/api/opiniones/materias-en-curso` | Registrar opinión: materias en curso |
| CU10 | GET | `/api/opiniones/existe` | Verificar opinión existente |
| CU11 | GET | `/api/mis-opiniones` | Consultar opiniones propias |
| CU11 | GET | `/api/mis-opiniones/carreras` | Consultar opiniones propias: carreras |
| CU12 | PUT | `/api/mis-opiniones` | Modificar opinión propia |
| CU13 | PUT | `/api/admin/acceso/contrasena-inicial` | Cambiar la contraseña inicial (primer ingreso) |
| CU13 | POST | `/api/admin/acceso/ingreso` | Iniciar sesión como administrador |
| CU14 | GET | `/api/admin/alumnos` | Consultar alumnos |
| CU15 | POST | `/api/admin/alumnos` | Dar de alta alumno |
| CU16 | PUT | `/api/admin/alumnos/{legajo}` | Modificar alumno |
| CU17 | POST | `/api/admin/alumnos/{legajo}/desactivacion` | Desactivar alumno |
| CU18 | GET | `/api/admin/carreras` | Consultar carreras |
| CU19 | POST | `/api/admin/carreras` | Dar de alta carrera |
| CU20 | PUT | `/api/admin/carreras/{id}` | Modificar carrera |
| CU21 | POST | `/api/admin/carreras/{id}/desactivacion` | Desactivar carrera |
| CU22 | GET | `/api/admin/materias` | Consultar materias registradas |
| CU23 | POST | `/api/admin/materias` | Dar de alta materia |
| CU24 | PUT | `/api/admin/materias/{id}` | Modificar materia |
| CU25 | POST | `/api/admin/materias/{id}/desactivacion` | Desactivar materia |
| CU26 | GET | `/api/admin/docentes` | Consultar docentes |
| CU27 | POST | `/api/admin/docentes` | Dar de alta docente |
| CU28 | PUT | `/api/admin/docentes/{dni}` | Modificar docente |
| CU29 | POST | `/api/admin/docentes/{dni}/desactivacion` | Desactivar docente |
| CU30 | POST | `/api/admin/plan-estudio` | Asociar materia a carrera |
| CU31 | PUT | `/api/admin/plan-estudio` | Modificar asociación carrera-materia |
| CU31 | GET | `/api/admin/plan-estudio/carreras/{idCarrera}` | Materias asociadas a una carrera |
| CU32 | POST | `/api/admin/materias-en-curso` | Registrar materia en curso de alumno |
| CU32 | GET | `/api/admin/materias-en-curso/alumnos/{legajo}` | y CU33 Buscar alumno activo por legajo |
| CU33 | DELETE | `/api/admin/materias-en-curso/{id}` | Quitar materia en curso de alumno |
| CU33 | GET | `/api/admin/materias-en-curso/alumnos/{legajo}/materias` | Materias en curso de un alumno |
| CU34 | POST | `/api/admin/asignaciones` | Asignar docente a materia |
| CU35 | GET | `/api/admin/asignaciones` | Asignaciones activas de una materia |
| CU35 | POST | `/api/admin/asignaciones/{id}/desactivacion` | Desactivar asignación docente |
| CU36 | POST | `/api/admin/importaciones` | Importar datos desde archivo |
| CU37 | POST | `/api/admin/docentes/{dni}/reactivacion` | Reactivar docente |
| CU38 | POST | `/api/admin/alumnos/{legajo}/reactivacion` | Reactivar alumno |

Listados de apoyo para los selects del panel (D13 a D17 de `docs/PLAN.md`):

| Método | Ruta | Uso |
|---|---|---|
| GET | `/api/admin/carreras/activas` | select de carreras activas: CU15, CU16, CU30, CU31, CU34 y CU35 |
| GET | `/api/admin/carreras/todas` | filtro por carrera: CU14 y CU22 |
| GET | `/api/admin/materias/activas` | select de materias activas: CU30 |
| GET | `/api/admin/docentes/activos` | select de docentes activos: CU34 |
| GET | `/api/admin/plan-estudio/carreras/{idCarrera}/materias-activas` | materias activas de la carrera: CU32, CU34 y CU35 |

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
| `/usuario` | alumno | CU05 Ver perfil y CU06 Cambiar contraseña; "Cerrar sesión", en el encabezado, es CU04 |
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

Prueba en el navegador (etapa 10): `pruebas/navegador/recorrido.mjs` maneja Chrome headless por el protocolo DevTools, sin dependencias, y recorre las pantallas como un usuario. Escribe con eventos de teclado y navega con clics.
- Alumno: ingreso, CU07 y CU08 con y sin el mínimo de 3 opiniones, carga de una opinión y su duplicado, CU12 con cancelación, cierre de sesión y cambio de usuario en la misma pestaña.
- Administrador: primer ingreso con cambio de contraseña y todas las pantallas del panel.

Falla ante excepciones JS, `console.error` o respuestas 5xx, y guarda capturas de cada pantalla. Necesita la base recién cargada:

```bash
docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -q < db/schema.sql && docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -q < db/seed.sql
ORIGEN=http://localhost:3000 node pruebas/navegador/recorrido.mjs      # CHROME=<ruta> si Chrome no está en la ubicación por defecto
```

Con `cacheComponents`, Next.js deja montadas las rutas visitadas y conserva su estado. Por eso:
- la valoración se arma de cero para cada docente;
- la modificación de una opinión parte siempre de lo guardado;
- el árbol se vuelve a crear cuando cambia la sesión (ver `ProveedorSesion`).

## Despliegue de producción

Sigue el diagrama de despliegue (`docs/diseno/UTN_Opina_Diagrama_de_Despliegue.pdf`): `docker-compose.yml` levanta tres contenedores.
- `proxy`: Nginx 1.27, puertos 80 y 443, con TLS. Redirige HTTP a HTTPS y deriva `/` al frontend y `/api/` a la API.
- `frontend`: Node.js 20, compilado con `NEXT_PUBLIC_API_URL=/api` desde `frontend/.env.production`.
- `api`: Java 21 Eclipse Temurin.

PostgreSQL 16 y el SMTP institucional (STARTTLS, 587) son servidores aparte.

```bash
cp deploy/produccion.env.example deploy/produccion.env   # base de datos, SMTP, URL pública y contraseña inicial del administrador
# certificado de la facultad en deploy/certs/fullchain.pem y deploy/certs/privkey.pem
# (para probar en una máquina local: bash deploy/generar-certificado.sh)
docker compose up -d --build                             # https://<servidor>/
```

Para actualizar una versión ya desplegada se usa el mismo comando. Si solo se reconstruyen el frontend o la API (`docker compose up -d --build frontend api`), después hay que reiniciar el proxy con `docker compose restart proxy`. Nginx resuelve la dirección interna de los contenedores al arrancar, y los recreados cambian de dirección: sin el reinicio, el sitio responde 502.

La base se crea en el servidor de base de datos con `db/schema.sql`. `db/seed.sql` solo se carga para una demostración.

Imágenes:
- `api`: el JDK 21 Temurin compila con `./mvnw` y la imagen final lleva solo el JRE, con un usuario sin privilegios.
- `frontend`: servidor standalone de Next.js sobre Node.js 20.

Ambas usan variantes Alpine. Swagger (`/swagger-ui.html`) no queda expuesto: el proxy solo deriva `/` y `/api/`.

**Prueba local del despliegue** (en una máquina que ya usa los puertos 80 y 443). La API del contenedor usa la base y Mailpit del entorno de desarrollo a través de `host.docker.internal`; ver los valores en `deploy/produccion.env.example`.

```bash
bash deploy/generar-certificado.sh
PUERTO_HTTP=8088 PUERTO_HTTPS=8443 docker compose up -d --build   # https://localhost:8443 (http://localhost:8088 redirige)
# las pruebas de punta a punta, a través del proxy (certificado autofirmado):
echo insecure > /tmp/.curlrc && CURL_HOME=/tmp API=https://localhost:8443/api bash pruebas/etapa6_admin.sh
IGNORAR_CERTIFICADO=1 ORIGEN=https://localhost:8443 node pruebas/navegador/recorrido.mjs
docker compose down
```
