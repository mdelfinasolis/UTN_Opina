# UTN Opina — Plan de implementación

> Estado: **Paso 0 (análisis), sin código todavía.**
> Fuentes leídas completas: `UTN_Opina_Requerimientos.pdf/.docx` (RF01–RF39, RNF01–RNF15, glosario, matriz), `Especificaciones_Casos_de_Uso_UTN_Opina.pdf` (CU01–CU38), `UTN_Opina_Casos_de_Uso.pdf`, `UTN_Opina_Diagrama_de_Clases (4).pdf` (9 hojas), `UTN_Opina_DER (1).pdf` (2 hojas), `UTN_Opina_Diagrama_de_Despliegue (2).pdf` y `UTN Opina · Prototipo.html` (desempaquetado: pantalla *Alumno* y pantalla *Administrador*).
> Prioridad ante contradicciones: **fichas de CU > requerimientos > diagrama de clases / DER > prototipo.**

---

## 1. Resumen de la arquitectura

```
Navegador ──HTTPS──▶ Nginx (prod) ──▶ frontend Next.js :3000  (App Router + TypeScript)
                                  └─▶ api Spring Boot :8080 (/api/**) ──JDBC──▶ PostgreSQL 16 (utn_opina, 13 tablas)
                                                               └──SMTP──▶ correo institucional (dev: Mailpit 1025 / web 8025)
```

### Backend (`/api`, Java 21, Spring Boot 3, Maven). Paquete raíz `utnopina` con los paquetes de la hoja 1

| Paquete | Contenido |
|---|---|
| `presentacion` | `ControladorAcceso`, `ControladorPerfil`, `ControladorOpiniones`, `ControladorCargaOpinion`, `ControladorMisOpiniones`, `ControladorAccesoAdmin`, `ControladorAlumnos`, `ControladorCatalogo`, `ControladorPlanEstudio`, `ControladorCursada`, `ControladorAsignaciones`, `ControladorImportacion`, `FiltroSesion` (Intercepting Filter), `ManejadorGlobalExcepciones` (`@RestControllerAdvice`) |
| `servicios` | `IGestorAutenticacion`, `IGestorCuenta`, `IGestorConsulta`, `IGestorOpinion`, `IGestorAlumno`, `IGestorCarrera`, `IGestorMateria`, `IGestorDocente`, `IGestorPlanEstudio`, `IGestorCursada`, `IGestorAsignacion`, `IGestorImportacion`, más las excepciones `ReglaNegocioException` y `NoEncontradoException` |
| `servicios.impl` | `Gestor*Impl` (controladores GRASP) y `CalculadorValoracion` |
| `dto` | los DTO de la hoja 3, con los mismos nombres y atributos |
| `persistencia.dao` | `GenericDAO<T,ID>`, las 11 interfaces DAO y `DAOFactory` (Singleton + Abstract Factory) |
| `persistencia.jpa` | `GenericDAOJPA<T,ID>` (con `EntityManager`), los 11 `*DAOJPA` y `DAOFactoryJPA` |
| `dominio` | las entidades JPA y los enum de la hoja 2: `Usuario` (`@MappedSuperclass`), `Alumno`, `Administrador`, `Carrera`, `Materia`, `CarreraMateria`, `Docente`, `AsignacionDocente`, `MateriaEnCurso`, `Opinion`, `Respuesta` / `RespuestaPuntuada` / `RespuestaSiNo`, `Pregunta`, `TokenUnSoloUso` / `CodigoVerificacion` / `EnlaceRecuperacion`, `EstadoRegistro`, `EstadoCuenta`, `TipoPregunta` |
| `infraestructura.seguridad` | `HasherContrasena` / `BCryptHasher` (costo 12), `ReglaContrasena` con 5 reglas (`LongitudRegla`, `MayusculaRegla`, `MinusculaRegla`, `NumeroRegla`, `SinEspaciosRegla`), `ValidadorContrasena`, `GeneradorToken`, `GestorSesion` (Singleton) y `Sesion` |
| `infraestructura.correo` | `ServicioCorreo`, `ServicioCorreoInstitucionalAdapter` (Adapter), `ClienteCorreoInstitucional` (envuelve `JavaMailSender`) y `CorreoNoDisponibleException` |
| `infraestructura.importacion` | `ImportadorDatos` (Template Method, `importar()` final) y sus 7 subclases, `ImportadorFactory`, `LectorArchivo` / `LectorCSV` / `LectorExcel` (Strategy), `LectorArchivoFactory`, `ArchivoTabular`, `Fila` y `TipoImportacion` |

**Reglas:**
- Los controladores solo validan el formato con Bean Validation y delegan en `IGestor*`.
- La lógica de negocio vive solo en `Gestor*Impl`.
- Los gestores obtienen los DAO con `DAOFactory.getInstancia().getXDAO()` y devuelven siempre DTO.
- `DAOFactoryJPA` recibe el `EntityManager` compartido de Spring (proxy transaccional), así `@Transactional` funciona en los gestores. **No se usa `JpaRepository`.**

**Sesión:**
- `GestorSesion` guarda en memoria `token → Sesion` y vence las sesiones tras 30 minutos de inactividad (un `@Scheduled` llama a `expirarInactivas()`).
- `FiltroSesion` lee `Authorization: Bearer <token>`, verifica el rol según la ruta (`/api/admin/**` → ADMINISTRADOR; `/api/perfil`, `/api/consultas`, `/api/opiniones`, `/api/mis-opiniones` → ALUMNO) y responde 401/403 con un `ErrorDTO`.

**Errores:** `ManejadorGlobalExcepciones` traduce las excepciones a un `ErrorDTO {estado, mensaje, errores, fecha}`:
- `ReglaNegocioException` → 409 o 422;
- `NoEncontradoException` → 404;
- validación → 400, con un mensaje por campo;
- `CorreoNoDisponibleException` → 503.

### Frontend (`/frontend`, Next.js App Router + TypeScript)

- Cliente `fetch` tipado contra `NEXT_PUBLIC_API_URL`. El token de sesión se guarda en `sessionStorage`. Si la API responde 401, se borra la sesión y se redirige al ingreso que corresponde.
- Estética del prototipo: azul marino `#0A1F44`, azul `#1B4F9C`, fondo `#F3F5F9`, Space Grotesk para títulos e Inter para texto, escala SVG de "arañas", diseño responsive.
- Logo: el símbolo de la UTN en SVG (`components/SimboloUtn.tsx`), azul sobre fondo claro y blanco sobre el marino. Es también la "araña" de las puntuaciones y el ícono de la pestaña.
- Validación en el cliente con los mismos límites que el backend (`lib/validaciones.ts`).
- Cada formulario tiene estados de carga, botones deshabilitados mientras se procesa y modales de confirmación.

### Datos
- `db/schema.sql`: tablas, CHECK, UNIQUE e índices únicos parciales de la hoja 2 del DER.
- `db/seed.sql`: datos de prueba.
- `docker-compose.dev.yml` monta `db/` en `/docker-entrypoint-initdb.d`, así que los dos scripts se ejecutan solos al crear la base.
- Hibernate en modo `ddl-auto=validate`, para que falle si el mapeo no coincide con el DER.
- `db/verificacion/verificar_schema.sql` compara el catálogo de PostgreSQL con el DER (columnas, tipos, nulabilidad, PK, FK, UNIQUE, CHECK e índices parciales). `db/verificacion/probar_restricciones.sql` intenta violar cada restricción y deshace todo. Están en una subcarpeta para que `initdb` no los ejecute.
- La base se crea con intercalación ICU `es-AR`, para que los listados alfabéticos ordenen bien las tildes y la ñ (con la intercalación por defecto de la imagen alpine, "Álgebra" quedaba después de "Zeta").
- `asignacion_docente.estado` tiene `CHECK (estado IN ('ACTIVO', 'INACTIVO'))`, agregado en la versión corregida del DER (faltaba en la anterior). El esquema tiene 19 CHECK.
- Las altas con `SERIAL` (IDENTITY en Hibernate) se insertan en cuanto se persisten. Cuando un gestor da de baja una asignación y da de alta otra para el mismo docente y materia, tiene que hacer flush de la baja antes, por el índice `ux_asignacion_activa`.

---

## 2. Los 38 CU: endpoint REST y pantalla

Convenciones:
- Todas las rutas cuelgan de `/api`.
- 🔓 = público, 🎓 = sesión de alumno, 🛠 = sesión de administrador.
- Los listados del administrador devuelven `PaginaDTO` con `tamanio = 10` y se piden con `?pagina=0..n`.

| CU | Nombre | Método y ruta | Gestor.método | Pantalla (frontend) |
|---|---|---|---|---|
| CU01 | Registrarse 🔓 | `POST /acceso/registro` → `POST /acceso/registro/{legajo}/verificacion` → `POST /acceso/registro/{legajo}/contrasena` | `IGestorCuenta.solicitarRegistro / verificarCodigo / definirContrasena` | `/` pestaña **Registrarse** (pasos 1 a 3) |
| CU02 | Iniciar sesión como alumno 🔓 | `POST /acceso/ingreso` | `IGestorAutenticacion.iniciarSesionAlumno` | `/` pestaña **Iniciar sesión** |
| CU03 | Restablecer contraseña 🔓 | `POST /acceso/restablecimiento` · `GET /acceso/restablecimiento/{enlace}` · `POST /acceso/restablecimiento/{enlace}` | `IGestorCuenta.solicitarRestablecimiento / validarEnlace* / restablecerContrasena` | `/restablecer` y `/restablecer/[enlace]` |
| CU04 | Cerrar sesión 🎓🛠 | `POST /acceso/cierre` | `IGestorAutenticacion.cerrarSesion` | botón "Cerrar sesión" del encabezado del alumno y del menú lateral del administrador |
| CU05 | Consultar perfil 🎓 | `GET /perfil` | `IGestorCuenta.consultarPerfil` | `/usuario` |
| CU06 | Modificar contraseña 🎓 | `PUT /perfil/contrasena` | `IGestorCuenta.modificarContrasena` | `/usuario` (panel "Modificar contraseña") |
| CU07 | Consultar materias 🎓 | `GET /consultas/carreras` · `GET /consultas/carreras/{idCarrera}/plan` · `GET /consultas/carreras/{idCarrera}/materias/{idMateria}/docentes` | `IGestorConsulta.listarCarreras / consultarPlan / listarDocentes` | `/opiniones` |
| CU08 | Consultar valoración de docente 🎓 | `GET /consultas/carreras/{idCarrera}/materias/{idMateria}/docentes/{dni}/valoracion` | `IGestorConsulta.consultarValoracion` | `/opiniones/valoracion?carrera=&materia=&docente=` |
| CU09 | Registrar opinión 🎓 | `GET /opiniones/materias-en-curso` · `GET /opiniones/docentes?idCarrera=&idMateria=` · `POST /opiniones` | `IGestorOpinion.listarMateriasEnCurso / listarDocentesParaOpinar / registrarOpinion` | `/cargar` (pasos Materia → Docente → Cuestionario) |
| CU10 | Verificar opinión existente (include) | `GET /opiniones/existe?dniDocente=&idCarrera=&idMateria=`*, además de la verificación interna de `POST /opiniones` | `IGestorOpinion.verificarOpinionExistente` | `/cargar`, al elegir un docente |
| CU11 | Consultar opiniones propias 🎓 | `GET /mis-opiniones/carreras`* · `GET /mis-opiniones?idCarrera=` | `IGestorOpinion.listarCarrerasConOpiniones* / consultarOpinionesPropias` | `/mis-opiniones` |
| CU12 | Modificar opinión propia 🎓 | `PUT /mis-opiniones` (body `OpinionDTO` con `idOpinion`) | `IGestorOpinion.modificarOpinion` | `/mis-opiniones/[idOpinion]/modificar` |
| CU13 | Iniciar sesión como administrador 🔓 | `POST /admin/acceso/ingreso` · `PUT /admin/acceso/contrasena-inicial` | `IGestorAutenticacion.iniciarSesionAdministrador / cambiarContrasenaInicial` | `/admin` (y su paso de cambio inicial) |
| CU14 | Consultar alumnos 🛠 | `GET /admin/alumnos?legajo=&dni=&apellido=&idCarrera=&estado=&pagina=` | `IGestorAlumno.buscar` | `/admin/alumnos` |
| CU15 | Dar de alta alumno 🛠 | `POST /admin/alumnos` | `IGestorAlumno.darDeAlta` | `/admin/alumnos`, modal "Dar de alta alumno" |
| CU16 | Modificar alumno 🛠 | `PUT /admin/alumnos/{legajo}` | `IGestorAlumno.modificar` | `/admin/alumnos`, modal "Modificar alumno" |
| CU17 | Desactivar alumno 🛠 | `POST /admin/alumnos/{legajo}/desactivacion` | `IGestorAlumno.desactivar` | `/admin/alumnos`, confirmación |
| CU18 | Consultar carreras 🛠 | `GET /admin/carreras?texto=&estado=&pagina=` | `IGestorCarrera.buscar` | `/admin/carreras` |
| CU19 | Dar de alta carrera 🛠 | `POST /admin/carreras` | `IGestorCarrera.darDeAlta` | `/admin/carreras`, modal |
| CU20 | Modificar carrera 🛠 | `PUT /admin/carreras/{id}` | `IGestorCarrera.modificar` | `/admin/carreras`, modal |
| CU21 | Desactivar carrera 🛠 | `POST /admin/carreras/{id}/desactivacion` | `IGestorCarrera.desactivar` | `/admin/carreras`, confirmación |
| CU22 | Consultar materias registradas 🛠 | `GET /admin/materias?texto=&idCarrera=&estado=&pagina=` | `IGestorMateria.buscar` | `/admin/materias` |
| CU23 | Dar de alta materia 🛠 | `POST /admin/materias` | `IGestorMateria.darDeAlta` | `/admin/materias`, modal |
| CU24 | Modificar materia 🛠 | `PUT /admin/materias/{id}` | `IGestorMateria.modificar` | `/admin/materias`, modal |
| CU25 | Desactivar materia 🛠 | `POST /admin/materias/{id}/desactivacion` | `IGestorMateria.desactivar` | `/admin/materias`, confirmación |
| CU26 | Consultar docentes 🛠 | `GET /admin/docentes?dni=&texto=&estado=&pagina=` | `IGestorDocente.buscar` | `/admin/docentes` |
| CU27 | Dar de alta docente 🛠 | `POST /admin/docentes` | `IGestorDocente.darDeAlta` | `/admin/docentes`, modal |
| CU28 | Modificar docente 🛠 | `PUT /admin/docentes/{dni}` | `IGestorDocente.modificar` | `/admin/docentes`, modal |
| CU29 | Desactivar docente 🛠 | `POST /admin/docentes/{dni}/desactivacion` | `IGestorDocente.desactivar` | `/admin/docentes`, confirmación |
| CU30 | Asociar materia a carrera 🛠 | `POST /admin/plan-estudio` | `IGestorPlanEstudio.asociar` | `/admin/asociaciones`, formulario "Asociar materia a carrera" |
| CU31 | Modificar asociación carrera-materia 🛠 | `GET /admin/plan-estudio/carreras/{idCarrera}`* · `PUT /admin/plan-estudio` | `IGestorPlanEstudio.listarAsociaciones / modificarAnio` | `/admin/asociaciones`, tabla y modal "Modificar año" |
| CU32 | Registrar materia en curso de alumno 🛠 | `GET /admin/materias-en-curso/alumnos/{legajo}` · `POST /admin/materias-en-curso` | `IGestorCursada.buscarAlumnoActivo / registrarMateriaEnCurso` | `/admin/materias-en-curso`, botón "Registrar materia en curso" |
| CU33 | Quitar materia en curso de alumno 🛠 | `GET /admin/materias-en-curso/alumnos/{legajo}/materias`* · `DELETE /admin/materias-en-curso/{id}` | `IGestorCursada.listarMateriasEnCurso / quitarMateriaEnCurso` | `/admin/materias-en-curso`, botón "Quitar materia en curso" |
| CU34 | Asignar docente a materia 🛠 | `POST /admin/asignaciones` | `IGestorAsignacion.asignar` | `/admin/asignaciones`, formulario "Asignar docente a materia" |
| CU35 | Desactivar asignación docente 🛠 | `GET /admin/asignaciones?idCarrera=&idMateria=`* · `POST /admin/asignaciones/{id}/desactivacion` | `IGestorAsignacion.listarActivas / desactivar` | `/admin/asignaciones`, sección "Desactivar asignación docente" |
| CU36 | Importar datos desde archivo 🛠 | `POST /admin/importaciones` (multipart: `tipo`, `archivo`) | `IGestorImportacion.importar` | `/admin/importar` |
| CU37 | Reactivar docente 🛠 | `POST /admin/docentes/{dni}/reactivacion` | `IGestorDocente.reactivar` | `/admin/docentes`, confirmación |
| CU38 | Reactivar alumno 🛠 | `POST /admin/alumnos/{legajo}/reactivacion` | `IGestorAlumno.reactivar` | `/admin/alumnos`, confirmación |

\* Endpoint o método que **no figura** en la hoja 8 del diagrama de clases y hace falta para cumplir la ficha. Se justifica en la sección 4.

**Endpoints auxiliares de selección (🛠):** los formularios de las fichas necesitan listas completas y ordenadas alfabéticamente, que un listado paginado de 10 no resuelve.

| Ruta | Devuelve | Lo usan |
|---|---|---|
| `GET /admin/carreras/todas` | todas las carreras | filtros de CU14 y CU22 |
| `GET /admin/carreras/activas` | carreras activas | CU15, CU16, CU30, CU31, CU34, CU35 |
| `GET /admin/materias/activas` | materias activas | CU30 |
| `GET /admin/docentes/activos` | docentes activos, por apellido | CU34 |
| `GET /admin/plan-estudio/carreras/{id}/materias-activas` | materias activas de una carrera | CU32, CU34, CU35 |

---

## 3. Trazabilidad RF → CU → endpoint → pantalla

| RF | CU | Endpoint principal | Pantalla |
|---|---|---|---|
| RF01 | CU01 | `POST /api/acceso/registro` (+ `/verificacion`, `/contrasena`) | `/` → Registrarse |
| RF02 | CU02 | `POST /api/acceso/ingreso` (y `ValidadorContrasena` en todas las altas de contraseña) | `/` → Iniciar sesión |
| RF03 | CU02 | `SesionDTO.opcionesMenu` = Opiniones, Cargar opinión, Mis opiniones, Usuario | encabezado del alumno |
| RF04 | CU03 | `POST /api/acceso/restablecimiento` (+ `/{enlace}`) | `/restablecer`, `/restablecer/[enlace]` |
| RF05 | CU04 | `POST /api/acceso/cierre` | redirige a `/` o `/admin` |
| RF06 | CU05 | `GET /api/perfil` | `/usuario` |
| RF07 | CU06 | `PUT /api/perfil/contrasena` | `/usuario` |
| RF08 | CU07 | `GET /api/consultas/carreras/{id}/plan`, `.../docentes` | `/opiniones` |
| RF09 | CU08 | `GET /api/consultas/.../valoracion` | `/opiniones/valoracion` |
| RF10 | CU09, CU10 | `POST /api/opiniones` | `/cargar` |
| RF11 | CU10 | `GET /api/opiniones/existe` + chequeo en `POST /api/opiniones` | `/cargar` (aviso con enlace a Mis opiniones) |
| RF12 | CU11 | `GET /api/mis-opiniones?idCarrera=` | `/mis-opiniones` |
| RF13 | CU12 | `PUT /api/mis-opiniones` | `/mis-opiniones/[id]/modificar` |
| RF14 | CU13 | `POST /api/admin/acceso/ingreso`, `PUT /api/admin/acceso/contrasena-inicial` | `/admin` |
| RF15 | CU14 | `GET /api/admin/alumnos` | `/admin/alumnos` |
| RF16 | CU15 | `POST /api/admin/alumnos` | `/admin/alumnos` |
| RF17 | CU16 | `PUT /api/admin/alumnos/{legajo}` | `/admin/alumnos` |
| RF18 | CU17 | `POST /api/admin/alumnos/{legajo}/desactivacion` | `/admin/alumnos` |
| RF19 | CU18 | `GET /api/admin/carreras` | `/admin/carreras` |
| RF20 | CU19 | `POST /api/admin/carreras` | `/admin/carreras` |
| RF21 | CU20 | `PUT /api/admin/carreras/{id}` | `/admin/carreras` |
| RF22 | CU21 | `POST /api/admin/carreras/{id}/desactivacion` | `/admin/carreras` |
| RF23 | CU22 | `GET /api/admin/materias` | `/admin/materias` |
| RF24 | CU23 | `POST /api/admin/materias` | `/admin/materias` |
| RF25 | CU24 | `PUT /api/admin/materias/{id}` | `/admin/materias` |
| RF26 | CU25 | `POST /api/admin/materias/{id}/desactivacion` | `/admin/materias` |
| RF27 | CU26 | `GET /api/admin/docentes` | `/admin/docentes` |
| RF28 | CU27 | `POST /api/admin/docentes` | `/admin/docentes` |
| RF29 | CU28 | `PUT /api/admin/docentes/{dni}` | `/admin/docentes` |
| RF30 | CU29 | `POST /api/admin/docentes/{dni}/desactivacion` | `/admin/docentes` |
| RF31 | CU30 | `POST /api/admin/plan-estudio` | `/admin/asociaciones` |
| RF32 | CU31 | `PUT /api/admin/plan-estudio` | `/admin/asociaciones` |
| RF33 | CU32 | `POST /api/admin/materias-en-curso` | `/admin/materias-en-curso` |
| RF34 | CU33 | `DELETE /api/admin/materias-en-curso/{id}` | `/admin/materias-en-curso` |
| RF35 | CU34 | `POST /api/admin/asignaciones` | `/admin/asignaciones` |
| RF36 | CU35 | `POST /api/admin/asignaciones/{id}/desactivacion` | `/admin/asignaciones` |
| RF37 | CU36 | `POST /api/admin/importaciones` | `/admin/importar` |
| RF38 | CU37 | `POST /api/admin/docentes/{dni}/reactivacion` | `/admin/docentes` |
| RF39 | CU38 | `POST /api/admin/alumnos/{legajo}/reactivacion` | `/admin/alumnos` |

| RNF | Cómo se cumple |
|---|---|
| RNF01 anonimato | Ningún DTO público (`DocenteMateriaDTO`, `ValoracionDTO`) incluye el legajo. `Opinion` guarda `legajo_alumno` solo para uso interno. Hay un test que lo verifica. |
| RNF02 hash con salt | `BCryptHasher` con costo 12 |
| RNF03 HTTPS | En producción, Nginx con TLS según el despliegue. En desarrollo, HTTP local (ver §4). |
| RNF04 un solo uso y 15 minutos | `TokenUnSoloUso.estaVigente()` y `marcarUsado()`; `fecha_vencimiento = fecha_emision + 15 min` |
| RNF05 30 minutos de inactividad | `GestorSesion` (`sesion.minutos-inactividad=30`) y redirección al ingreso en el frontend |
| RNF06 y RNF07 rendimiento | consultas con índices, conteo agregado y pool HikariCP |
| RNF08 responsive | layouts flex/grid del prototipo; menú lateral colapsable en el celular |
| RNF11 dominio | `@Pattern` + CHECK del DER `LIKE '%@frsf.utn.edu.ar'` |
| RNF12 español | toda la UI, los mensajes y la documentación |
| RNF14 leyenda | en `/opiniones` y en la valoración, con el texto exacto de CU07 y CU08 |
| RNF15 mínimo de 3 | `CalculadorValoracion.MINIMO_OPINIONES = 3` |
| RNF09, RNF10, RNF13 | operativos o legales, fuera del código (ver §4) |

---

## 4. Inconsistencias, dudas y decisiones tomadas

### 4.1 Entorno y material

1. **No existe la carpeta `prototipo/` con capturas.** El prototipo es un único `UTN Opina · Prototipo.html` empaquetado con dos tableros interactivos (alumno y administrador). Lo desempaqueté y usé su HTML/CSS y su lógica como referencia visual, de textos y de navegación. Lo copiaré a `docs/prototipo/`.
2. **El JDK instalado es el 23, no el 21.** Se compila con `<maven.compiler.release>21</maven.compiler.release>`, así que el bytecode y la API quedan en Java 21; los Dockerfile usan Temurin 21, como el despliegue. Recomiendo instalar Temurin 21.
3. **Maven está instalado pero no en el PATH.** La carpeta real es `C:\Maven\apache-maven-3.10.0-bin\…` y el PATH apunta a `C:\Maven\apache-maven-3.10.0\bin`. Voy a usar la ruta completa y agregar **Maven Wrapper** (`mvnw`) para no depender del PATH.
4. **La carpeta no es un repositorio Git.** Hago `git init`, creo `main` y `develop`, uso una rama `feature/*` por etapa con merge `--no-ff` a `develop` y al final merge a `main`. El repositorio va a ser **público en GitHub**: cuando el equipo pase la URL, se agrega el remoto `origin` y se suben `main` y `develop`.

### 4.2 Contradicciones entre documentos

5. **Desactivar un docente y sus asignaciones.** CU29 (paso 4) solo cambia el estado del docente, pero RF38 y CU37 dicen que, al reactivarlo, *"sus asignaciones anteriores **seguirán** inactivas"*, lo que supone que la desactivación las inactivó. **Decisión:** `GestorDocenteImpl.desactivar` también desactiva todas las asignaciones activas del docente (con `fecha_baja = hoy`). Por eso `GestorDocenteImpl` recibe además `AsignacionDocenteDAO` (en la hoja 5 solo tiene `docenteDAO`). **Resuelta en el diseño:** la versión actual de RF30 y de la ficha CU29 (paso 4 y postcondición) ya lo dice.
6. **Unicidad de los códigos de 6 dígitos.** El DER pone `UNIQUE(valor)` en `token_un_solo_uso` y los códigos de verificación son de 6 dígitos, así que puede haber colisiones con el tiempo. **Decisión:** `GeneradorToken` vuelve a generar el código mientras `TokenDAO.buscarPorValor` encuentre uno existente. Respeto el DER y lo dejo anotado como limitación de escala (un millón de valores posibles).
7. **CU01: definir la contraseña sin probar que se verificó el código.** `definirContrasena(legajo, c)` (hoja 5) solo recibe el legajo. **Decisión:** `verificarCodigo` marca el código como usado (un solo uso, RNF04), y `definirContrasena` exige que exista un `CodigoVerificacion` del alumno ya usado y todavía dentro de sus 15 minutos, con la cuenta pendiente de activación. Si no, responde "El código se encuentra vencido. Te enviaremos uno nuevo".
8. **CU01, paso 11 (código vencido):** se envía un código nuevo **y** se informa el error. El gestor emite el nuevo código sin revertirlo (`noRollbackFor = ReglaNegocioException` en ese método) y lanza la excepción con el mensaje de la ficha. Si el código ingresado no existe, es de otro alumno o ya se usó → "El código ingresado es incorrecto".
9. **CU13, primer ingreso del administrador.** `SesionDTO` (hoja 3) no indica si hay que cambiar la contraseña inicial, y `cambiarContrasenaInicial(token, c)` necesita un token. **Decisión:** agrego `primerIngreso: boolean` a `SesionDTO`. Mientras esté pendiente, `FiltroSesion` solo permite `PUT /admin/acceso/contrasena-inicial` y `POST /acceso/cierre` con ese token.
10. **CU03, validar el enlace al abrirlo (paso 9)** antes de mostrar el formulario. No hay método para eso en `IGestorCuenta`. **Decisión:** agrego `validarEnlace(enlace): void` y `GET /acceso/restablecimiento/{enlace}`; `restablecerContrasena` vuelve a validarlo.
11. **CU10 desde la interfaz.** El prototipo y la ficha CU09 (paso 7) verifican la opinión existente **al elegir el docente**, antes de mostrar el cuestionario, pero `ControladorCargaOpinion` no expone esa verificación. **Decisión:** agrego `GET /opiniones/existe`, que delega en `IGestorOpinion.verificarOpinionExistente` (el método ya está en la hoja 5). `registrarOpinion` también la invoca, como «include».
12. **CU11: carreras con opiniones.** El paso 2 pide listar las carreras en las que el alumno opinó y ningún método lo hace. **Decisión:** agrego `IGestorOpinion.listarCarrerasConOpiniones(legajo): List<CarreraDTO>` y `GET /mis-opiniones/carreras`.
13. **CU31: nombre de la materia.** El paso 4 muestra el nombre, pero `AsociacionCarreraMateriaDTO` no lo tiene. **Decisión:** agrego `materia: String` y `materiaActiva: boolean`, de solo lectura.
14. **Rutas de listado que faltan en la hoja 8:**
    - `GET /admin/plan-estudio/carreras/{id}` (CU31),
    - `GET /admin/materias-en-curso/alumnos/{legajo}/materias` (CU33),
    - `GET /admin/asignaciones?…` (CU35).

    Los métodos ya existen en las interfaces de la hoja 5; solo se exponen.
15. **Listas completas para los formularios** (§2, endpoints auxiliares). Se agregan:
    - `IGestorCarrera.listarActivas()` y `listarTodas()`,
    - `IGestorMateria.listarActivas()`,
    - `IGestorDocente.listarActivos()`,
    - `MateriaDAO.listarActivas()`.

    Sin estos métodos no se pueden cumplir los selects de las fichas, que piden listas completas y en orden alfabético.
16. **CU04 para el administrador.** `cerrarSesion` solo está en `ControladorAcceso` (`/api/acceso`). **Decisión:** el mismo `POST /api/acceso/cierre` sirve para los dos roles, porque cierra la sesión del token recibido.
17. **Importadores y nombres.** Los archivos de CU36 identifican carreras y materias **por nombre**, pero los importadores (hoja 7) solo conocen su `IGestor*`. **Decisión:** en `validarFila()` cada importador resuelve los nombres a ids con consultas de solo lectura (`DAOFactory.getInstancia().getCarreraDAO().buscarActivaPorNombre(…)`), y en `registrarFila()` delega en el gestor de la carga individual. Así todas las reglas de unicidad y estado son las mismas. Cada fila se registra en su propia transacción, para que una fila rechazada no impida las válidas.
18. **Herencia sin discriminador.** `Respuesta` tiene dos subclases y una sola tabla (`respuesta`), pero el DER no incluye columna discriminadora. **Decisión:** `SINGLE_TABLE` con `@DiscriminatorFormula("CASE WHEN valor_si_no IS NULL THEN 'PUNTUACION' ELSE 'SI_NO' END")`, sin columnas extra. En cambio, `TokenUnSoloUso` usa la columna `tipo` del DER como discriminador.
19. **`Usuario`.** En la hoja 2 es una entidad abstracta, pero el DER no tiene tabla `usuario`. **Decisión:** `@MappedSuperclass` con `contrasenaHash`.

### 4.3 Ficha de CU vs. prototipo (gana la ficha)

20. **Mensajes de confirmación.** El prototipo incluye el nombre ("¿Confirmás la desactivación de Luna, Federico?…") y en CU33 agrega "Sus opiniones no se eliminan.". **Uso los textos exactos de las fichas**, y muestro el nombre del registro como título del modal, fuera del mensaje.
21. **Mis opiniones.** El prototipo muestra todas las opiniones juntas, con la carrera fija. Sigo CU11: carrera → años (solo los que tienen opiniones) → materia → docentes → respuestas. Mantengo la estética del prototipo.
22. **Opinión que no se puede modificar.** El prototipo muestra "Esta opinión no puede modificarse porque el docente no tiene una asignación activa…". La ficha solo oculta el botón "Modificar". **Decisión:** oculto el botón y muestro una nota informativa más general ("Esta opinión no puede modificarse porque la carrera, la materia o el docente están inactivos o el docente no tiene una asignación activa en esta materia y carrera."), porque el motivo puede ser cualquiera de las cuatro condiciones de RF13.
23. **"Descargar plantilla" en Importar datos.** Está en el prototipo pero no en RF37 ni en CU36. **No se implementa** (decisión del equipo). La pantalla de importación tiene solo lo que dicen CU36 y el diagrama de clases: tipo de datos, archivo, "Importar", "Cancelar" y el resumen de filas registradas y rechazadas. La tabla de columnas requeridas del prototipo se muestra solo como texto de ayuda, porque CU36 (observaciones) define esas columnas.
24. **Nombres de las columnas de importación.** Los documentos las describen en prosa; el prototipo da los encabezados exactos, y adopto esos: `legajo,dni,nombre,apellido,correo_institucional,carreras` · `nombre` · `nombre,descripcion` · `dni,nombre,apellido` · `carrera,materia,anio_plan` · `legajo_alumno,carrera,materia` · `dni_docente,carrera,materia`. El encabezado se compara sin distinguir mayúsculas y sin BOM. El **número de fila** es la fila física del archivo, con el encabezado como fila 1 (como en Excel).
25. **Cantidad de opiniones del docente.** El prototipo la muestra en la tarjeta. Para no debilitar RNF15, la muestro **solo** cuando hay 3 o más; con menos, aparece "Sin opiniones suficientes".
26. **Títulos de las preguntas Sí/No en la valoración.** El prototipo los abrevia. **Decisión:** uso el texto de la pregunta guardado en la tabla `pregunta`. Para las preguntas puntuadas uso `pregunta.caracteristica`, cargada con los nombres del prototipo: "Claridad al explicar", "Trato y predisposición", "Dinámica de las clases", "Adecuación de las explicaciones" y "Nivel de exigencia".

### 4.4 Ambigüedades resueltas con el criterio más coherente con las fichas

27. **CU07, docentes "asociados" a una materia y carrera:** los que tienen **alguna** asignación (activa o inactiva) en esa combinación, para permitir la consulta histórica (RF08). La leyenda "Inactivo" depende del `estado` del docente.
28. **CU05:** se listan todas las carreras del alumno, y las inactivas llevan la leyenda "(Inactiva)".
29. **Comparación de nombres únicos** (carreras y materias activas): sin distinguir mayúsculas y sin espacios sobrantes en el gestor. El índice parcial del DER se crea tal cual, sobre `nombre`.
30. **Filtros de texto** (apellido, nombre): búsqueda parcial sin distinguir mayúsculas. Legajo y DNI, coincidencia exacta.
31. **Orden de los listados:**
    - alumnos y docentes, por apellido y nombre;
    - carreras y materias, por nombre.

    Todos con collation en español.
32. **Mensajes de formato "debajo de cada campo":** las fichas no dan el texto exacto, solo dicen que se muestra "el formato requerido". Se define un texto por campo a partir de la descripción de la ficha. Por ejemplo:
    - legajo: "Ingresá un número entero de 1 a 99999.";
    - DNI: "Ingresá 8 dígitos, sin puntos.";
    - correo: "Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres).";
    - nombre y apellido: "Solo letras y espacios, hasta 100 caracteres.";
    - contraseña: "Entre 8 y 64 caracteres, con al menos una mayúscula, una minúscula y un número, sin espacios.";
    - confirmación: "Las contraseñas no coinciden.";
    - campo obligatorio: "Este campo es obligatorio.".

    El backend usa los mismos textos.
33. **Mensajes que no figuran en las fichas** (casos que la UI ya impide, pero que la API también tiene que validar), por ejemplo:
    - "La materia seleccionada no se encuentra en curso.";
    - "El docente no tiene una asignación activa en esta materia y carrera.";
    - "La opinión no puede modificarse.";
    - "Tu sesión expiró por inactividad. Iniciá sesión nuevamente." (RNF05).

    Los dejo en una lista propia, separada de los textos de las fichas.
34. **CU32 y CU33:**
    - "El alumno no posee carreras activas asociadas" se informa en CU32 después de buscar al alumno;
    - CU33 no exige carreras activas, porque puede haber materias en curso de una carrera que se desactivó.
35. **Desactivar una carrera o una materia** no toca las asignaciones ni las materias en curso, porque las fichas no lo piden. Igual quedan fuera de CU09 y CU12, que exigen carrera y materia activas.
36. **Legajo con ceros a la izquierda** ("01000" = 1000): el frontend y el backend lo convierten a número antes de validar.
37. **Enlace de recuperación:** `${app.frontend-url}/restablecer/{token}`, con un token seguro de 64 caracteres hexadecimales (cabe en `VARCHAR(64)`).
38. **Sesiones en memoria** (`GestorSesion` Singleton, como en el diagrama): se pierden si se reinicia la API. Es aceptable con una sola instancia, como en el despliegue.
39. **HTTPS (RNF03), backups (RNF10), disponibilidad (RNF09) y Ley 25.326 (RNF13):**
    - en desarrollo se trabaja con HTTP local;
    - el `docker-compose.yml` de producción con Nginx y TLS se incluye **solo si llego a probarlo**; si no, queda indicado como pendiente;
    - RNF09, RNF10 y RNF13 son operativos o legales y quedan documentados, no implementados.
40. **Dependencias que no están en el stack obligatorio pero se necesitan:**
    - Apache POI, para leer .xlsx (CU36);
    - Apache Commons CSV;
    - `spring-security-crypto`, solo para BCrypt, sin Spring Security completo, porque la seguridad la resuelven `FiltroSesion` y `GestorSesion` como en el diagrama;
    - Mockito y JaCoCo.

### 4.5 Decisiones de la etapa 3 (seguridad, sesión y correo)

41. **Códigos HTTP de los flujos alternativos.** El frontend decide con el código si vuelve al formulario o termina el CU:

    | Código | Significa | Ejemplos (mensaje textual de la ficha) | El frontend |
    |---|---|---|---|
    | 400 | formato inválido; `errores` trae el formato requerido por campo | CU01 alt. 4 y 15, CU02 alt. 4, CU03 alt. 4 y 12, CU06 alt. 4, CU13 alt. 4 y 6.3 | muestra el texto debajo de cada campo |
    | 401 | credenciales incorrectas o sesión vencida | CU02 alt. 5, CU13 alt. 5, RNF05 | vuelve al formulario / al ingreso |
    | 403 | usuario no habilitado | CU02 alt. 6, cambio inicial pendiente (CU13 alt. 6) | "Aceptar" y fin del CU |
    | 404 | no existe lo pedido | CU01 alt. 5, CU03 alt. 9, CU05 excepción | "Aceptar" y fin del CU |
    | 409 | el estado impide la operación | CU01 alt. 6 | "Aceptar" y fin del CU |
    | 422 | regla de negocio | CU01 alt. 7, 11 y 12, CU03 alt. 5, CU06 alt. 5 | vuelve al paso que indica la ficha |
    | 503 | servicio de correo no disponible | CU01 y CU03, flujo de excepción | "Aceptar" y fin del CU |

42. **Código y correo como parámetros de formulario.** `verificarCodigo(legajo, codigo: String)` y `solicitarRestablecimiento(correo: String)` reciben un `String`, como en la hoja 8. Se envían como parámetros de formulario (`application/x-www-form-urlencoded`), no en la URL, así no quedan en los registros de acceso y no hace falta un DTO nuevo.
43. **BCrypt y contraseñas largas.** BCrypt considera solo los primeros 72 bytes, y 64 caracteres con tildes o ñ pueden ocupar hasta 128 bytes en UTF-8. `BCryptHasher` aplica SHA-256 (Base64) antes de BCrypt solo cuando la contraseña supera 72 bytes. Las demás usan BCrypt estándar, así que los hash del seed se generan con cualquier implementación de BCrypt.
44. **Cuenta del administrador.** `InicializadorAdministrador` la crea al iniciar la API si no hay ninguna (`ADMIN_USUARIO` / `ADMIN_CONTRASENA_INICIAL`, por defecto `admin.opina` / `Inicial2026`), con primer ingreso pendiente. `seed.sql` también la inserta, con el hash de esa misma contraseña, para que la base de prueba sea completa y repetible.
45. **Sesión del administrador en el primer ingreso.** Al ingresar se abre la sesión, porque `cambiarContrasenaInicial(token, c)` necesita un token, y `SesionDTO.primerIngreso = true`. Mientras no cambie la contraseña, `FiltroSesion` rechaza con 403 ("Por seguridad, debés cambiar la contraseña inicial") todo `/api/admin/**` salvo `PUT /api/admin/acceso/contrasena-inicial`. El cierre de sesión es público. Después del cambio, la misma sesión accede al panel (CU13, alt. 6.5).
46. **Cerrar las sesiones del alumno desactivado (D25).** Al desactivar un alumno (CU17) se cierran sus sesiones abiertas; si no, podría seguir usando el sistema hasta 30 minutos, aunque RF02 solo permite el ingreso a alumnos activos. `GestorSesion.cerrarSesionesDe(legajo: Integer)` ya está implementado y probado (etapa 4); `GestorAlumnoImpl` lo invoca en la etapa 6.

### 4.6 Decisiones de la etapa 4 (consulta de opiniones)

47. **Menos de 3 opiniones en CU08 → 422 con el mensaje de la ficha.** `ValoracionDTO` (hoja 3) no tiene campos opcionales, a diferencia de `DocenteMateriaDTO.scoringGeneral [0..1]`. `CalculadorValoracion.calcular` lanza `ReglaNegocioException` con "Aún no hay suficientes opiniones para mostrar una valoración", y la respuesta no lleva **ningún** dato parcial (ni promedios ni cantidades). El frontend muestra el mensaje en el lugar de la valoración y el CU termina. CU07, alt. 4 ("La carrera seleccionada no posee materias registradas") también es 422: el frontend vuelve al paso 2.
48. **Listado de docentes con menos de 3 opiniones** (decisión 25, llevada a la API): `scoringGeneral = null`, `cantidadOpiniones = 0` y `opinionesSuficientes = false`. La cantidad exacta no sale de la API, así que tampoco puede mostrarse por error.
49. **Cálculo.** El scoring general es el promedio de **todas** las respuestas puntuadas de la combinación (CU08, observaciones), no el promedio de los promedios. Con 5 respuestas puntuadas por opinión dan lo mismo, pero el criterio queda explícito. Promedios con un decimal, redondeando la mitad hacia arriba (3,65 → 3,7). El frontend los muestra con coma decimal y pinta las arañas redondeando al entero más cercano, como el prototipo.
50. **Inactivos y leyendas.** La API informa `estado` en carreras y materias y `activo` en docentes. El frontend (etapa 8) usa las marcas del prototipo:
    - en el select de carreras, " (Inactiva)" junto al nombre;
    - materias y docentes, la etiqueta gris "Inactiva" / "Inactivo";
    - la leyenda de RNF14 con el texto exacto de CU07 y CU08 (`Mensajes.LEYENDA_VALORACIONES`), debajo de los docentes y de la valoración.

    En la valoración, el prototipo agrega "No se muestra la identidad de quienes opinaron."; la ficha no lo dice, así que se usa solo la leyenda de la ficha.
51. **Datos que la interfaz no envía**, pero la API valida (lista de la decisión 33):
    - carrera inexistente → 404 "La carrera seleccionada no existe.";
    - materia no asociada a la carrera → 404 "La materia seleccionada no pertenece a la carrera.";
    - docente sin ninguna asignación en la combinación (precondición de CU08) → 404 "El docente no está asociado a la materia y carrera seleccionadas.";
    - DNI con formato inválido → 400.
52. **`MateriaDTO.carreras`** queda vacía en el plan de una carrera (la carrera ya se conoce). La completa el ABM de materias (CU22).
53. **Rendimiento (RNF06).** El listado de docentes lee las opiniones de cada docente asociado (pocos por materia). Con el seed, los tiempos medidos son de 6 ms para el listado, 12 ms para la valoración y 14 ms para el plan.

### 4.7 Decisiones de la etapa 5 (registro y modificación de opiniones)

54. **Textos del cuestionario.** El diagrama no tiene un endpoint de preguntas. Las 7 preguntas del seed tienen `id = orden` (1 a 7, verificado en `etapa5_opiniones.sh`). `RespuestaDTO.idPregunta` usa ese número, y el frontend muestra los textos de RF10 en ese orden. La API valida contra la tabla `pregunta`, así que el texto del frontend nunca define qué se guarda.
55. **Validación de las respuestas (CU09, alt. 9.1).** Faltan respuestas o un valor está fuera de rango → 400. Los errores van por campo, con la clave `pregunta1` … `pregunta7` en el orden del cuestionario: "Esta pregunta es obligatoria" o "Elegí de 1 a 5 arañas.". Las puntuadas exigen `aranias` de 1 a 5 y `valorSiNo` nulo; las Sí/No, lo inverso.
56. **Orden de los controles de `registrarOpinion`.**
    1. combinación completa → 400 (`dniDocente`, `idCarrera`, `idMateria`);
    2. alumno activo → 403;
    3. carrera-materia existente y vigente (carrera y materia activas) y materia en curso del alumno → 422 "La materia seleccionada no se encuentra en curso.";
    4. docente activo con asignación activa en la combinación → 422 "El docente no tiene una asignación activa en esta materia y carrera.";
    5. opinión existente (CU10) → 409 con el mensaje de la ficha;
    6. respuestas → 400 (decisión 55).

    Los controles 3 y 4 cubren pedidos que la interfaz no arma (decisión 33). Así el 409 nunca revela opiniones sobre combinaciones que el alumno no puede ver.
57. **Códigos de éxito.** `POST /api/opiniones` → 201 y `PUT /api/mis-opiniones` → 204, sin cuerpo (`ResponseEntity<Void>`, como en el diagrama). El frontend muestra los mensajes de la ficha ("Tu opinión fue registrada correctamente", "Tu opinión fue modificada correctamente"), que también están en `Mensajes`. La fecha de la opinión se toma del `Clock` de la API, no del cliente.
58. **Modificable (CU11 y CU12).** `OpinionPropiaDTO.modificable` es verdadero si la carrera y la materia están activas, el docente está activo **y** hay una asignación activa en la combinación. Cubre la observación de CU12: si la asignación se desactivó y luego se reasignó al docente, la opinión vuelve a ser modificable. `modificarOpinion` repite el control (422 "La opinión no puede modificarse."). Una opinión ajena o inexistente da 404, la misma respuesta en los dos casos, para no revelar que existe.
59. **Orden de Mis opiniones.** Por año del plan, materia y docente (apellido y nombre), con el orden alfabético es-AR. El select de carreras (D6) lista solo las carreras con opiniones del alumno, en orden alfabético.

### 4.8 Decisiones de la etapa 6 (administración)

60. **La validación de formato de las cargas del administrador está en los gestores**, no en los controladores (`ValidadorCampos`). Así la carga individual y la importación de CU36 (decisión 17) aplican exactamente las mismas reglas. Los errores salen como 400, uno por campo y en el orden del formulario, con los textos de la decisión 32. Además:
    - "Solo letras y espacios" admite letras con tilde, ñ y diéresis (`\p{L}`);
    - se quitan los espacios sobrantes antes de validar y de guardar ("  María   José " → "María José");
    - el correo institucional se guarda en minúsculas (el CHECK del DER compara `LIKE '%@frsf.utn.edu.ar'`);
    - una descripción en blanco se guarda nula.
61. **Códigos.** Altas → 201; modificaciones, desactivaciones, reactivaciones y CU33 → 204, todos sin cuerpo (como en el diagrama). El frontend muestra los mensajes de éxito de las fichas, que están en `Mensajes`. Duplicados (CU15, CU16, CU19, CU20, CU23, CU24, CU27, CU30, CU32, CU34) → 409 con el texto de la ficha. Precondiciones de estado (modificar o desactivar algo inactivo, reactivar algo activo, carrera o materia inactiva en una asociación o asignación) → 422. Registro inexistente → 404.
62. **Listados que terminan el CU con un mensaje** (flujos alternativos de CU31 4.1, CU32 8.1, CU33 6.1, CU34 4.1, CU35 4.1 y 6.1) → 422 con el texto de la ficha, como en CU07 (decisión 47). En cambio, las búsquedas de CU14, CU18, CU22 y CU26 devuelven una página vacía, porque "sin resultados" es parte del paso 4 del flujo principal; el frontend muestra "No se encontraron … con los criterios ingresados".
63. **CU16, carreras del alumno.** `idsCarreras` lleva las carreras **activas** elegidas, y al menos una es obligatoria. Las inactivas que el alumno ya tiene se conservan aunque no se envíen, y pueden enviarse sin error. Una carrera inactiva que el alumno no tenía, o una inexistente → 400 "Elegí carreras activas.". Al quitar una carrera activa se borran las materias en curso del alumno en esa carrera (`eliminarPorAlumnoYCarrera`); las opiniones no cambian. El legajo de la ruta identifica al alumno, y el legajo y el DNI del cuerpo se ignoran (solo lectura).
64. **CU17.** En una sola transacción: estado inactivo y borrado de sus materias en curso (`eliminarPorAlumno`). Después se cierran sus sesiones (D25). El siguiente pedido con su token recibe 401, y un nuevo ingreso, 403 "No estás habilitado…". CU38 no recupera las materias en curso, como advierte su mensaje de confirmación.
65. **CU32: carreras del alumno.** `buscarAlumnoActivo` devuelve en `AlumnoDTO` solo las carreras **activas** del alumno, que son las del paso 6. Si la lista está vacía, el frontend muestra "El alumno no posee carreras activas asociadas" (alt. 6.1). El método es el mismo para CU33, que no exige carreras activas (decisión 34). `registrarMateriaEnCurso` vuelve a validar: la carrera tiene que ser una carrera activa del alumno (422) y la materia, una materia activa de esa carrera (422).
66. **CU30 y CU31.** Asociar exige carrera y materia activas. `listarAsociaciones` incluye las materias inactivas con `materiaActiva = false`, porque la ficha muestra "las materias asociadas" sin filtrar, y el frontend las marca "Inactiva". Se ordenan por año y materia. Un año fuera de rango da 400 "Elegí un año del 1 al 5."; 0 o ausente, "Este campo es obligatorio.".
67. **CU34.** Se exige docente activo (422), y la materia tiene que estar asociada a la carrera, con las dos activas (422 "La materia seleccionada no es una materia activa de la carrera."). Si el docente tuvo una asignación desactivada en la misma combinación, se crea otra (CU34, observaciones). Con eso sus opiniones vuelven a ser modificables (CU35, observaciones; verificado en `etapa6_admin.sh`).
68. **Nombres repetidos.** La unicidad entre carreras activas y entre materias activas no distingue mayúsculas ni espacios sobrantes (decisión 29), y se compara con el nombre ya normalizado. El nombre de una carrera o materia inactiva puede volver a usarse, porque no se reactivan (CU19 y CU23, observaciones). El índice único parcial del DER respalda la regla en la base.
69. **Búsqueda de docentes (CU26):** `FiltroCatalogoDTO.texto` es el apellido (parcial) y `dni`, el DNI exacto. En carreras y materias, `texto` es el nombre. Un valor de un filtro que no se puede convertir (por ejemplo, letras en el legajo de CU14) da 400 "El valor ingresado no tiene el formato correcto.", en lugar del texto técnico de Spring.

---

### 4.9 Decisiones de la etapa 7 (importación, CU36)

70. **Formatos de archivo.** Se aceptan `.csv` y `.xlsx` (CU36, paso 2); `.xls` y cualquier otra extensión dan 400 "Elegí un archivo .csv o .xlsx de hasta 5 MB.". En el CSV:
    - el separador es la coma, pero si la primera línea no tiene comas y sí punto y coma, se usa `;`;
    - se lee en UTF-8 (con o sin BOM), y si los bytes no son UTF-8 válido se lee en Windows-1252.

    Así funciona sin cambios el "CSV (delimitado por comas)" que guarda Excel con la configuración regional en español. En el `.xlsx` se lee la primera hoja con el formato que muestra Excel. Un DNI o un legajo cargado como número se lee sin decimales ni separadores de miles. Las fórmulas se evalúan.
71. **Encabezados.** Se comparan sin distinguir mayúsculas y sin espacios sobrantes (" DNI " = "dni"). El orden de las columnas no importa y las columnas de más se ignoran. Las columnas requeridas son las de CU36 (observaciones), en minúsculas:
    - alumnos: `legajo, dni, nombre, apellido, correo_institucional, carreras`;
    - carreras: `nombre`;
    - materias: `nombre, descripcion`;
    - docentes: `dni, nombre, apellido`;
    - asociaciones: `carrera, materia, anio_plan`;
    - materias en curso: `legajo_alumno, carrera, materia`;
    - asignaciones: `dni_docente, carrera, materia`.

    Si falta alguna, no se registra ninguna fila (CU36, alt. 5.1). La respuesta es 400 con el mensaje de la ficha y el detalle en `errores.archivo` ("Columnas faltantes: dni, apellido.").
72. **Número de fila = número de fila de la planilla.** El encabezado es la fila 1. Las filas en blanco no se cuentan como registradas ni como rechazadas, pero sí ocupan su número, para que el administrador encuentre la fila tal como la ve en Excel.
73. **Una fila, una transacción.** `GestorImportacionImpl` no es transaccional, y cada fila se registra llamando al gestor de la carga individual (decisión 17), que abre su propia transacción. Así, una fila rechazada no deshace las anteriores, y las repetidas dentro del mismo archivo se detectan como duplicadas al llegar a la segunda.
74. **Motivo del rechazo.** Es el mismo texto que vería el administrador en la carga individual:
    - un error de formato u obligatoriedad se informa como "columna: mensaje", con el nombre de la columna del archivo (`correo_institucional`, `anio_plan`, `legajo_alumno`…), y si hay varios se listan todos en el orden del formulario;
    - un duplicado o una regla de negocio (409/422/404) usa el mensaje de la ficha, sin columna;
    - una carrera o materia que no existe o está inactiva da "carrera: No existe una carrera activa llamada «X».";
    - un error no previsto en una fila da "No se pudo registrar la fila." y se registra en el log, sin detener la importación.

    En alumnos, la columna `carreras` admite varias carreras separadas por `|`.
75. **Tamaño.** El máximo de 5 MB (CU36, paso 2; `importacion.tamanio-maximo`) lo controla `GestorImportacionImpl` y da 400 con el mismo mensaje de formato. El límite de multipart de Spring es de 6 MB, así que un archivo todavía más grande corta la subida antes de leerla. `ManejadorGlobalExcepciones` lo transforma en el mismo 400, en lugar de un 413 o 500 técnico. Un archivo vacío cuenta como "archivo obligatorio". Uno que no se puede leer (por ejemplo, un texto renombrado a `.xlsx`, o una comilla sin cerrar) da 400 "No se pudo leer el archivo. Verificá que sea un CSV o un Excel (.xlsx) válido.".
76. **Resultado.** Con el archivo leído, la respuesta es siempre 200 con `ResultadoImportacionDTO`, aunque se hayan rechazado todas las filas (CU36, paso 8). El frontend arma con eso el resumen. Las cuentas de alumnos importadas quedan en `PENDIENTE_ACTIVACION`, igual que en CU15.
77. **`GenericDAOJPA.primero`.** Ahora lee la lista (de a lo sumo una fila) en lugar de un stream. Fuera de una transacción, que es el caso de las búsquedas por nombre de la importación, el `EntityManager` compartido se cierra al volver de la llamada, y el stream quedaba leyendo un `ResultSet` cerrado. El cambio no altera el comportamiento dentro de una transacción. Se detectó en `etapa7_importacion.sh`, y las etapas 3 a 6 siguen en verde.

### 4.10 Decisiones de la etapa 8 (frontend)

78. **Todo se dibuja en el navegador.** La sesión vive en `sessionStorage` (RNF05: se pierde al cerrar la pestaña), así que ninguna pantalla puede armarse en el servidor sin saber quién la mira. Con `cacheComponents` de Next 16, el layout raíz envuelve la aplicación en `<Suspense>`, y `ProveedorSesion` lee la sesión con `use()` solo en el navegador. Los layouts de `(alumno)` y `admin/(panel)` hacen de guardia: sin sesión o con otro rol vuelven al ingreso, y el administrador con `primerIngreso` no sale de `/admin` hasta cambiar la contraseña (D1).
79. **401 = fin de la sesión.** `pedir()` agrega el token. Si una llamada autenticada recibe 401 (inactividad, RNF05, o alumno desactivado, decisión 46), borra la sesión, deja el mensaje de la API como aviso pendiente y vuelve al ingreso del rol, que lo muestra.
80. **Mismos textos que la API.** `lib/mensajes.ts` se genera desde `Mensajes.java` (`npm run mensajes`), así que los mensajes de las fichas son idénticos de los dos lados. Solo tres textos de cancelación existen únicamente en el frontend, porque la API nunca se entera de la cancelación (`lib/textos.ts`: CU01, CU03 y CU06).
81. **Validación en dos lugares.** El frontend valida el formato antes de enviar (legajo, DNI, correo, nombres, RF02 de contraseñas, campos obligatorios), para mostrar el formato requerido "debajo de cada campo" sin esperar. La API sigue siendo la que decide: sus 400 traen `errores` por campo con las mismas claves que los formularios, que se muestran en el mismo lugar.
82. **Listas que terminan el CU.** Cuando la API responde 422 con el mensaje de la ficha (carrera sin asociaciones o sin materias activas, alumno sin materias en curso, sin asignaciones activas), la pantalla muestra ese texto con "Aceptar", que vuelve al estado inicial (CU31 a CU35, decisión 62). Las listas vacías del lado del alumno se muestran como estado vacío con el texto de su ficha.
83. **CU de a pares en una pantalla.** Las pantallas reúnen los CU que el menú de CU13 agrupa en una sola opción: Asociaciones (CU30 a la izquierda, CU31 a la derecha), Materias en curso (CU32 y CU33 empiezan igual, buscando el legajo, así que la búsqueda se hace una vez y debajo se ve el registro y las materias con "Quitar") y Asignaciones (CU34 y CU35). Cada CU conserva sus pasos, mensajes y botones.
84. **Carga de datos.** `usePedido` (en `lib/`) pide una ruta cada vez que cambia y guarda la respuesta junto con la ruta que la pidió: una respuesta tardía de una carrera o página anterior no pisa la actual, y el estado solo cambia al llegar la respuesta. Al paginar o recargar se sigue viendo la respuesta anterior hasta que llega la nueva. Las búsquedas del administrador (`useBusqueda`) y los selects (`useLista`) usan el mismo mecanismo.
85. **La selección queda en la URL.** CU07 (`?carrera&materia`), CU08 (`&docente`) y CU11 (`?carrera&opinion`) guardan la elección en la URL, así "Volver" desde la valoración o desde la modificación de una opinión regresa a la misma carrera y materia, y el botón Atrás del navegador funciona.
86. **CU36 sin plantilla.** No hay "Descargar plantilla" (decisión de la etapa 1). La pantalla muestra en una tabla las columnas requeridas de cada tipo (decisión 71) y resalta las del tipo elegido. El archivo se controla antes de subirlo (extensión y 5 MB), y el resumen muestra filas registradas, rechazadas y el motivo de cada una.
87. **Accesibilidad (RNF de usabilidad).** Cada campo tiene su `label`, los errores se asocian con `aria-describedby` y `aria-invalid`, los avisos usan `role="status"` o `alert`, los diálogos son `role="dialog"` con foco inicial, Escape para cancelar y devolución del foco, y las tablas tienen `caption` para lectores de pantalla.

### 4.11 Decisiones de la etapa 9 (pruebas)

88. **La capa de presentación se prueba con MockMvc sin contexto.** `PruebaControlador` arma los controladores reales con gestores simulados y el `ManejadorGlobalExcepciones` real (`MockMvcBuilders.standaloneSetup`). Así se verifica el contrato HTTP de cada CU (ruta, código, cuerpo, errores por campo y la llamada al gestor) en milisegundos, sin levantar Spring ni la base. Los manejadores que ese armado no alcanza (límite de multipart, ruta inexistente, validación fuera de Spring MVC, error no previsto) se prueban llamándolos directamente.
89. **Letras en el legajo de un filtro.** La prueba de CU14 mostró una diferencia: `?legajo=abc` respondía "El valor ingresado no tiene el formato correcto.", y `?legajo=100000`, el formato del legajo. Ahora un valor que no se puede convertir en un campo de legajo da el mismo "Ingresá un número entero de 1 a 99999." que en el cuerpo JSON y en la ruta, como pide la ficha ("debajo de cada campo erróneo se muestra el formato requerido"). Se actualizó `etapa6_admin.sh` (259 verificaciones en verde).
90. **Qué queda fuera de la cobertura unitaria.** Las clases de configuración de Spring (`ConfiguracionWeb`, `ConfiguracionSeguridad`) se ejercitan al arrancar la API y en las pruebas de punta a punta. Los DAO JPA se prueban contra PostgreSQL en `PersistenciaDAOJPAIT`, que corre aparte porque necesita la base. Con eso, la cobertura unitaria de líneas es del 82%, y los servicios clave de la etapa están en 96% a 100%.

### 4.12 Decisiones de la etapa 10 (README, seed y despliegue)

91. **Despliegue según el diagrama.** `docker-compose.yml` levanta los tres contenedores del diagrama de despliegue: `proxy` (Nginx 1.27), `frontend` (Node.js 20) y `api` (Java 21 Eclipse Temurin). PostgreSQL 16 y el SMTP institucional quedan como servidores externos, configurados en `deploy/produccion.env`, que no se versiona. Imágenes:
    - `api`: el JDK compila con el `./mvnw` del proyecto y la imagen final lleva solo el JRE, con un usuario sin privilegios.
    - `frontend`: servidor standalone de Next.js, compilado con `NEXT_PUBLIC_API_URL=/api`, así que el navegador llama a la API por el mismo origen y no hace falta CORS.

    Ambas usan variantes Alpine. Compilar e instalar en una sola etapa evita duplicar `node_modules` en la imagen intermedia.
92. **Nginx.** Redirige HTTP a HTTPS (RNF03), acepta solo TLS 1.2 y 1.3, negocia HTTP/2 y agrega HSTS, `nosniff`, `X-Frame-Options` y `Referrer-Policy`. Deriva `/api/` a la API y el resto al frontend. Swagger no queda expuesto. La prueba del despliegue encontró dos problemas:
    - La plantilla se llamaba `utn-opina.conf.template`, así que el sitio de ejemplo de la imagen seguía respondiendo en el puerto 80 con 404 en lugar de redirigir. Ahora es `default.conf.template` y lo reemplaza.
    - Un archivo de más de 7 MB recibía la página 413 de Nginx en lugar del mensaje de CU36 (`etapa7_importacion.sh` a través del proxy). Ahora Nginx responde en `/api/` con el mismo 400 y el mismo JSON que la API (`DATOS_INVALIDOS` y `errores.archivo = FORMATO_ARCHIVO`).
93. **Estado conservado entre navegaciones.** Con `cacheComponents`, Next.js 16 no desmonta las rutas ni los layouts que se dejan: los oculta con `<Activity>` y conserva su estado, incluso si cambia el usuario. La prueba en el navegador encontró tres errores por eso, y los tres se corrigieron:
    - **CU08:** pasar de un docente con valoración a otro con menos de 3 opiniones mostraba el scoring del anterior junto al aviso "Aún no hay suficientes opiniones" (violaba RNF15). Ahora el detalle tiene como clave carrera, materia y docente.
    - **CU12:** cancelar cambios y volver a entrar mostraba los cambios cancelados como si estuvieran guardados. Ahora el formulario tiene como clave `bfcacheId`: cada entrada desde Mis opiniones parte de lo guardado, y Atrás del navegador sigue restaurando.
    - **CU04:** después de cerrar sesión, el siguiente usuario de la misma pestaña encontraba "Cerrar sesión" deshabilitado, porque quedaba el estado `cerrando` del layout. Ahora `ProveedorSesion` vuelve a crear el árbol cuando cambia el token.
94. **Valoración sin parámetros.** `/opiniones/valoracion` sin carrera, materia y docente (enlace roto o escrito a mano) llamaba a `/docentes//valoracion` y mostraba "El recurso solicitado no existe". Ahora vuelve a `/opiniones` sin llamar a la API.
95. **Prueba en el navegador.** `pruebas/navegador/recorrido.mjs` maneja Chrome headless por el protocolo DevTools, sin dependencias nuevas. Escribe con eventos de teclado, navega con clics (navegación del lado del cliente, que es donde aparecen los errores de la decisión 93) y falla ante excepciones JS, `console.error` o respuestas 5xx. Cubre ingreso y validaciones, CU07 y CU08 con y sin mínimo, CU09 y CU10, CU12 con cancelación, CU04 con cambio de usuario, CU13 con la contraseña inicial y todas las pantallas del administrador. Resultado: 59 verificaciones en verde, contra `next start` y contra el despliegue en HTTPS.
96. **Recorrido de los 38 CU con el seed.** `seed.sql` tiene todos los casos de la sección 5 y no cambió en esta etapa. Las pruebas de punta a punta recargan la base y cubren los 38 CU con sus flujos alternativos. Se corrieron contra la API local y contra el despliegue a través de Nginx, todas en verde en los dos casos:

    | Prueba | Verificaciones |
    |---|---|
    | etapa 3 | 153 |
    | etapa 4 | 115 |
    | etapa 5 | 80 |
    | etapa 6 | 259 |
    | etapa 7 | 73 |
    | etapa 8 | 22 |

    `mvn verify` da 333 pruebas unitarias sin fallas, con 82,4% de líneas y 81,1% de ramas.
97. **Símbolo de la UTN como logo y como "araña".** Las "arañas" de la escala de puntuación son el símbolo de la UTN, no un arácnido. `components/SimboloUtn.tsx` lo dibuja en SVG con `currentColor`. Se usa en el logo (azul sobre fondo claro, blanco sobre el marino), en la escala de solo lectura y en el selector del cuestionario (azul las elegidas, gris las demás), y como ícono de la pestaña (`app/icon.svg`, que reemplaza al `favicon.ico` de Next). Ya no hace falta el archivo `public/logo-utn.png`. En la interfaz no aparece la palabra "arañas": la escala se lee como puntaje ("4 puntos", "3,5 de 5", "Elegí un puntaje de 1 a 5"), y la API usa el mismo texto en su mensaje de validación.

## 5. Datos de prueba previstos (`seed.sql`)

| Dato | Contenido |
|---|---|
| Administrador | `admin.opina`, primer ingreso pendiente, contraseña inicial documentada en el README |
| Alumnos | activo con cuenta activa (Herrera, Camila, 24817, 2 carreras); activo con cuenta pendiente (para CU01); inactivo (Quiroga, Nicolás, para CU38 y el rechazo de CU02); varios más para la paginación (más de 10) |
| Carreras | ISI, Industrial, Civil, Eléctrica y la Tecnicatura en Programación inactiva |
| Materias | las del prototipo, con "Sistemas de Gestión" inactiva y descripciones en algunas; una carrera sin materias (para CU07 alt. 4) |
| Docentes | con 3 o más opiniones, con menos de 3 y uno inactivo (Benítez, Hugo) |
| Asignaciones | activas e inactivas, incluido el caso "asignación desactivada y luego reasignada" (CU12, observación) |
| Materias en curso | de Camila, incluida una con un docente sobre el que ya opinó (para CU10) |
| Preguntas y opiniones | las 7 preguntas; opiniones de ejemplo de varios alumnos |

---

## 6. Etapas y verificación

| # | Rama | Etapa | Verificación antes de pasar a la siguiente |
|---|---|---|---|
| 1 | `feature/estructura` | Repo, `.gitignore`, `docker-compose.dev.yml` (PostgreSQL 16 y Mailpit), esqueleto Maven y Next.js, diagramas en `/docs` | `docker compose up`, `mvn verify` vacío, `npm run build` |
| 2 | `feature/dominio-dao` | Entidades, `schema.sql` y DAO + `DAOFactory` | la API arranca con `ddl-auto=validate` contra el schema |
| 3 | `feature/seguridad-sesion-correo` | CU01–CU06 y CU13, `FiltroSesion`, Mailpit | curl de registro (código visto en Mailpit), ingreso, restablecimiento, perfil, cambio inicial del administrador |
| 4 | `feature/consulta-opiniones` | CU07 y CU08, `CalculadorValoracion` | curl con docentes de más y de menos de 3 opiniones |
| 5 | `feature/registro-opiniones` | CU09–CU12 | curl: alta, duplicado, modificación permitida y bloqueada |
| 6 | `feature/abm-admin` | CU14–CU35, CU37, CU38 | curl de cada CU y de sus flujos alternativos |
| 7 | `feature/importacion` | CU36 | CSV y XLSX con filas válidas y rechazadas, archivo de más de 5 MB, columnas faltantes |
| 8 | `feature/frontend` | todas las pantallas | `npm run lint`, `npm run build` y `pruebas/etapa8_frontend.mjs` (pedidos de las pantallas y CORS) |
| 9 | `feature/tests` | JUnit 5 + Mockito, 80% o más en `GestorOpinionImpl`, `GestorCuentaImpl` y `CalculadorValoracion` (y `ValidadorContrasena`) | `mvn test` en verde y reporte JaCoCo en `api/target/site/jacoco/index.html` |
| 10 | `feature/readme-seed` | README completo, `seed.sql` final y despliegue (`docker-compose.yml`, `deploy/`) | recorrido de los 38 CU con el seed (pruebas de punta a punta y `pruebas/navegador/recorrido.mjs`), también contra el despliegue en HTTPS; `PLAN.md` actualizado con lo hecho y lo probado |

Commits con Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`), uno o más por etapa.

---

## 7. Cambios al diseño

**D1–D25: incorporados al diseño.** La versión actual del diagrama de clases (en `docs/diseno/`) ya los incluye, con los nombres que figuran abajo. Todo lo demás se implementa con los nombres y firmas de las hojas 1 a 9.

| # | Clase (paquete) | Firma agregada o modificada | Motivo |
|---|---|---|---|
| D1 | `SesionDTO` (`dto`) | `+ primerIngreso: boolean` | CU13, alt. 6: el frontend tiene que saber que debe pedir el cambio de la contraseña inicial antes de mostrar el panel. Mientras sea `true`, `FiltroSesion` solo admite el cambio inicial y el cierre de sesión. |
| D2 | `IGestorCuenta` (`servicios`) y `GestorCuentaImpl` | `+ validarEnlace(enlace: String): void` | CU03, paso 9: verificar que el enlace es válido y está vigente **al abrirlo**, antes de mostrar el formulario. |
| D3 | `ControladorAcceso` (`presentacion`) | `+ validarEnlace(enlace: String): ResponseEntity<Void>` → `GET /api/acceso/restablecimiento/{enlace}` | Expone D2. |
| D4 | `TokenDAO` (`persistencia.dao`) y `TokenDAOJPA` | `+ buscarUltimoPorAlumno(legajo: Integer, tipo: String): Optional<TokenUnSoloUso>` | CU01, decisión 7: `definirContrasena` exige un código de verificación ya validado y todavía vigente, para que nadie pueda definir la contraseña de otro alumno solo con su legajo. |
| D5 | `ControladorCargaOpinion` (`presentacion`) | `+ verificarOpinionExistente(dniDocente: String, idCarrera: Long, idMateria: Long): ResponseEntity<Boolean>` → `GET /api/opiniones/existe` | CU09, paso 7, y CU10: la verificación se hace al elegir el docente, antes de mostrar el cuestionario. Delega en `IGestorOpinion.verificarOpinionExistente`, que ya existe. |
| D6 | `IGestorOpinion` (`servicios`) y `GestorOpinionImpl` | `+ listarCarrerasConOpiniones(legajo: Integer): List<CarreraDTO>` | CU11, paso 2: el select de carrera muestra solo las carreras en las que el alumno tiene opiniones. |
| D7 | `ControladorMisOpiniones` (`presentacion`) | `+ listarCarreras(): ResponseEntity<List<CarreraDTO>>` → `GET /api/mis-opiniones/carreras` | Expone D6. |
| D8 | `AsociacionCarreraMateriaDTO` (`dto`) | `+ materia: String`, `+ materiaActiva: boolean` (solo lectura) | CU31, paso 4: se muestra el nombre de la materia. CU32, CU34 y CU35 filtran las materias activas. |
| D9 | `IGestorPlanEstudio` (`servicios`) y `GestorPlanEstudioImpl` | `+ listarMateriasActivas(idCarrera: Long): List<AsociacionCarreraMateriaDTO>` | CU32 (paso 8), CU34 (paso 4) y CU35 (paso 4): "materias activas asociadas a la carrera seleccionada". |
| D10 | `ControladorPlanEstudio` (`presentacion`) | `+ listarAsociaciones(idCarrera: Long): ResponseEntity<List<AsociacionCarreraMateriaDTO>>` → `GET /api/admin/plan-estudio/carreras/{idCarrera}`; `+ listarMateriasActivas(idCarrera: Long): ResponseEntity<List<AsociacionCarreraMateriaDTO>>` → `GET /api/admin/plan-estudio/carreras/{idCarrera}/materias-activas` | Expone `IGestorPlanEstudio.listarAsociaciones` (que ya existe, CU31) y D9. |
| D11 | `ControladorCursada` (`presentacion`) | `+ listarMateriasEnCurso(legajo: Integer): ResponseEntity<List<MateriaEnCursoDTO>>` → `GET /api/admin/materias-en-curso/alumnos/{legajo}/materias` | CU33, paso 6. Expone `IGestorCursada.listarMateriasEnCurso`, que ya existe. |
| D12 | `ControladorAsignaciones` (`presentacion`) | `+ listarActivas(idCarrera: Long, idMateria: Long): ResponseEntity<List<AsignacionDTO>>` → `GET /api/admin/asignaciones?idCarrera=&idMateria=` | CU35, paso 6. Expone `IGestorAsignacion.listarActivas`, que ya existe. |
| D13 | `IGestorCarrera` (`servicios`) y `GestorCarreraImpl` | `+ listarActivas(): List<CarreraDTO>`, `+ listarTodas(): List<CarreraDTO>` | Selects completos y en orden alfabético: carreras activas en CU15, CU16, CU30, CU31, CU34 y CU35; todas las carreras en los filtros de CU14 y CU22. |
| D14 | `IGestorMateria` (`servicios`) y `GestorMateriaImpl` | `+ listarActivas(): List<MateriaDTO>` | CU30, paso 2: select con todas las materias activas. |
| D15 | `MateriaDAO` (`persistencia.dao`) y `MateriaDAOJPA` | `+ listarActivas(): List<Materia>` | Da soporte a D14 (`CarreraDAO` y `DocenteDAO` ya tienen su equivalente). |
| D16 | `IGestorDocente` (`servicios`) y `GestorDocenteImpl` | `+ listarActivos(): List<DocenteDTO>` | CU34, paso 4: select con todos los docentes activos, por apellido. |
| D17 | `ControladorCatalogo` (`presentacion`) | `+ listarCarrerasActivas()`, `+ listarCarrerasTodas()`, `+ listarMateriasActivas()`, `+ listarDocentesActivos()`, todas `ResponseEntity<List<…>>` → `GET /api/admin/carreras/activas`, `/carreras/todas`, `/materias/activas`, `/docentes/activos` | Exponen D13, D14 y D16. |
| D18 | `GestorDocenteImpl` (`servicios.impl`) | `- asignacionDAO: AsignacionDocenteDAO`; `desactivar(dniDocente)` también desactiva las asignaciones activas del docente | Decisión 1 (RF38 y CU37): al reactivar un docente, "sus asignaciones anteriores seguirán inactivas". |
| D19 | `AsignacionDocenteDAO` (`persistencia.dao`) y `AsignacionDocenteDAOJPA` | `+ listarActivasPorDocente(dniDocente: String): List<AsignacionDocente>` | Da soporte a D18. |
| D20 | `AsignacionDocenteDAO` (`persistencia.dao`) y `AsignacionDocenteDAOJPA` | `+ listarPorCarreraMateria(idCarrera: Long, idMateria: Long): List<AsignacionDocente>` | CU07: la consulta de docentes incluye a los que dictaron la materia aunque su asignación ya esté inactiva, porque sus opiniones siguen siendo consultables. |

Métodos auxiliares de dominio (no cambian el comportamiento ni las interfaces; encapsulan reglas que el diagrama deja implícitas):

| Clase | Métodos | Motivo |
|---|---|---|
| `Usuario` | `getIdentificador(): String`, `getRol(): String` (abstractos) | `GestorSesion` guarda la sesión sin distinguir alumno o administrador. |
| `Alumno` | `estaActivo()`, `modificarDatos(dni, nombre, apellido, correo)` | CU12 (control de alumno inactivo) y CU16. |
| `Carrera` | `modificarNombre(nombre)` | CU19. |
| `Materia` | `modificar(nombre, descripcion)` | CU23. |
| `Docente` | `modificar(nombre, apellido)`, `getApellidoYNombre()` | CU27 y el formato "Apellido, Nombre" de los listados. |
| `Respuesta` | `copiarValorDe(Respuesta)` (visibilidad de paquete) | CU10: al modificar una opinión se actualiza cada respuesta en su lugar, porque `UNIQUE (id_opinion, id_pregunta)` impide borrar e insertar en el mismo flush. |

Cambios de las etapas 3 y 4, también incorporados:

| # | Clase (paquete) | Firma agregada o modificada | Motivo |
|---|---|---|---|
| D21 | `ReglaNegocioException` (`servicios`) y enum `TipoError` | `- tipo: TipoError {VALIDACION 400, CREDENCIALES 401, NO_HABILITADO 403, CONFLICTO 409, REGLA 422}`, `- errores: Map<String, String>`, `+ validacion(errores): ReglaNegocioException`, `+ getTipo(): TipoError` | El diagrama nombra la excepción, pero no sus atributos. El tipo define el código HTTP (decisión 41), y `errores` lleva el formato requerido "debajo de cada campo erróneo" cuando lo detecta el gestor (las reglas de RF02). |
| D22 | `GestorSesion` (`infraestructura.seguridad`) | `+ configurarMinutosInactividad(minutos: int): void`, `+ configurarReloj(reloj: Clock): void`, `+ cantidadSesiones(): int` | Los 30 minutos de RNF05 se leen de `sesion.minutos-inactividad`, y el reloj es el de la zona de Argentina. Sirven para probar el vencimiento sin esperar media hora. `Sesion` recibe el `Clock` en su constructor. |
| D23 | `InicializadorAdministrador` (`servicios.impl`), clase nueva, «CommandLineRunner» | `+ run(args: String...): void` | CU13, observaciones: "la cuenta del administrador se crea al poner en marcha el sistema" (decisión 44). |
| D24 | `ManejadorGlobalExcepciones` (`presentacion`) | `+ manejarCorreo(e: CorreoNoDisponibleException)` (503), `+ manejarFormato(e: HttpMessageNotReadableException)` (400), `+ manejarInesperado(e: Exception)` (500), todas `ResponseEntity<ErrorDTO>` | La hoja 6 indica que el adaptador «lanza» `CorreoNoDisponibleException`, y CU01 y CU03 piden un mensaje para ese caso. Los demás manejadores evitan que un error de formato llegue como 500. |
| D25 | `GestorSesion` y `GestorAlumnoImpl` | `+ cerrarSesionesDe(legajo: Integer): void`; `GestorAlumnoImpl - sesiones: GestorSesion` lo usa al desactivar | Decisión 46: el alumno desactivado (CU17) pierde el acceso de inmediato. |

Detalle que **no figura en el diagrama** (para incorporar si el equipo lo considera necesario):

| # | Clase (paquete) | Firma | Motivo |
|---|---|---|---|
| D26 | `ManejadorGlobalExcepciones` (`presentacion`) | Además de los de D24, manejadores de 400 para los errores de formato que detecta Spring antes de llegar al controlador: parámetros validados (`HandlerMethodValidationException`, `ConstraintViolationException`), tipo de parámetro incorrecto, parámetro o encabezado faltante; 404 para ruta inexistente; 405/415 para método o tipo de contenido no admitido | Sin ellos, un DNI mal escrito en la ruta de CU08 o letras en un id respondían 500 "Ocurrió un error inesperado" (lo detectó la prueba de la etapa 4). |
| D27 | `GestorMateriaImpl` (`servicios.impl`) | `- carreraMateriaDAO: CarreraMateriaDAO` (la hoja 4 solo tiene `materiaDAO`) | CU22, paso 4: el listado muestra las "carreras asociadas" de cada materia (`MateriaDTO.carreras`). Se leen las asociaciones una vez por búsqueda y se agrupan por materia. |
| D28 | `AsignacionDocente` (`dominio`) | `+ desactivar(fecha: LocalDate): void` (se conserva `desactivar()`) | CU29 y CU35 registran la fecha de baja con el `Clock` de la aplicación, como el resto de las fechas, y las pruebas no dependen del día en que corren. |
| D29 | `LectorArchivoFactory` (`infraestructura.importacion`) y clase nueva `ArchivoIlegibleException` | `+ admite(nombreArchivo: String): boolean`; `LectorArchivo.leer` lanza `ArchivoIlegibleException` | CU36, paso 2: el gestor rechaza la extensión antes de leer (400 de formato). Un archivo con la extensión correcta pero contenido ilegible se distingue de un error interno (decisión 75). |
| D30 | `GestorImportacionImpl` (`servicios.impl`) | `- tamanioMaximo: long` (propiedad `importacion.tamanio-maximo`, 5 MB por defecto, `ImportadorDatos.TAMANIO_MAXIMO`) | CU36, paso 2. Es configurable, y las pruebas lo usan con un valor chico. |
| D31 | `ManejadorGlobalExcepciones` (`presentacion`) | `+ manejarArchivoGrande(e: MaxUploadSizeExceededException): ResponseEntity<ErrorDTO>` (400) | Decisión 75: un archivo que supera el límite de multipart recibe el mismo mensaje que uno de más de 5 MB. |

Métodos de apoyo de la importación, sin efecto en las interfaces:
- `Fila`: `estaVacia()` y `getNumero()`;
- `ArchivoTabular`: `normalizarEncabezado(String)`, `getEncabezados()` y `getFilas()`;
- `ImportadorDatos`: ayudas protegidas para las subclases (`carreraActiva`, `materiaActiva`, `entero`, `exigirEntero`, `exigirCarreraYMateria`, `columna`).

Clases de apoyo sin efecto en el diseño: `ValidadorCampos` (validación de formato de las cargas del administrador en la capa de negocio, decisión 60), `Conversores` (entidad → DTO y orden alfabético es-AR compartidos por los gestores), `Mensajes` (textos de las fichas en un solo lugar; también la leyenda de RNF14), `Formatos` (expresiones regulares de los DTO), `ControlContrasena` (control común de RF02 en los gestores), `ConfiguracionSeguridad` y `ConfiguracionWeb` (beans, CORS, registro de `FiltroSesion`, OpenAPI). `CambioContrasenaDTO` tiene el grupo de validación `ConContrasenaActual`, que usa solo CU06.

Aclaración que no cambia el diseño: CU04 para el administrador usa el mismo `ControladorAcceso.cerrarSesion` (`POST /api/acceso/cierre`), que cierra la sesión del token recibido sin importar el rol.
