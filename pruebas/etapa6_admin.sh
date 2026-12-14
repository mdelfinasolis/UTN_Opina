#!/usr/bin/env bash
# =====================================================================================
# Prueba de punta a punta de la etapa 6: administración.
#   CU14–CU17 y CU38 (alumnos), CU18–CU21 (carreras), CU22–CU25 (materias),
#   CU26–CU29 y CU37 (docentes), CU30–CU31 (plan de estudios), CU32–CU33 (materias en curso)
#   y CU34–CU35 (asignaciones docentes).
#
# Requisitos: base levantada (docker-compose.dev.yml), API corriendo, curl y node.
# Uso:        API=http://localhost:8080/api bash pruebas/etapa6_admin.sh
#
# ATENCIÓN: recarga db/schema.sql y db/seed.sql (borra todos los datos).
# =====================================================================================
source "$(dirname "$0")/comun.sh"

js() { node -e 'const j = JSON.parse(require("fs").readFileSync(0, "utf8")); const r = eval(process.argv[1]); console.log(typeof r === "string" ? r : JSON.stringify(r));' "$1" <<<"$CUERPO"; }
id_carrera() { sql "SELECT id FROM carrera WHERE nombre = '$1' ORDER BY id LIMIT 1"; }
id_materia() { sql "SELECT id FROM materia WHERE nombre = '$1' ORDER BY id LIMIT 1"; }
nombres() { js 'j.map(x => x.nombre ?? x.materia ?? x.docente).join(" | ")'; }
largo() { js 'j.length'; }
total() { js 'j.totalElementos'; }
# Repite una letra N veces (para probar largos máximos).
repetir() { printf "%${2}s" | tr ' ' "$1"; }

titulo "Preparación: base con schema.sql + seed.sql"
recargar_base
ISI=$(id_carrera 'Ingeniería en Sistemas de Información'); IND=$(id_carrera 'Ingeniería Industrial')
CIVIL=$(id_carrera 'Ingeniería Civil'); ELEC=$(id_carrera 'Ingeniería Eléctrica')
TEC=$(id_carrera 'Tecnicatura Universitaria en Programación')
BD=$(id_materia 'Bases de Datos'); ASI=$(id_materia 'Análisis de Sistemas de Información')
FIS=$(id_materia 'Física II'); SG=$(id_materia 'Sistemas de Gestión'); PYE=$(id_materia 'Probabilidad y Estadística')
GOMEZ=27456123; MEDINA=28963258; BENITEZ=20147852

paso "Ingreso del administrador y cambio de la contraseña inicial (CU13)"
llamar 200 POST /admin/acceso/ingreso '{"usuario":"admin.opina","contrasena":"Inicial2026"}'
ADMIN=$(campo token)
llamar 403 GET /admin/carreras "" "$ADMIN"
debe_decir "Por seguridad, debés cambiar la contraseña inicial"
llamar 204 PUT /admin/acceso/contrasena-inicial '{"nuevaContrasena":"Admin2026","confirmacion":"Admin2026"}' "$ADMIN"

titulo "Acceso: solo el administrador"
CAMILA=$(token_alumno 24817 Camila2026)
llamar 401 GET /admin/alumnos
llamar 403 GET /admin/alumnos "" "$CAMILA"
llamar 403 POST /admin/carreras '{"nombre":"Carrera de un alumno"}' "$CAMILA"

# =====================================================================================
titulo "CU18 Consultar carreras"
llamar 200 GET /admin/carreras "" "$ADMIN"
verificar "sin criterios: todas" "$(total)" "$(sql 'SELECT count(*) FROM carrera')"
verificar "orden alfabético" "$(js 'j.elementos.map(c => c.nombre).join(" | ")')" \
    "Ingeniería Civil | Ingeniería Eléctrica | Ingeniería en Sistemas de Información | Ingeniería Industrial | Tecnicatura Universitaria en Programación"
llamar 200 GET "/admin/carreras?texto=INGENIER&estado=ACTIVO" "" "$ADMIN"
verificar "nombre parcial, sin distinguir mayúsculas" "$(total)" "4"
llamar 200 GET "/admin/carreras?estado=INACTIVO" "" "$ADMIN"
verificar "solo inactivas" "$(js 'j.elementos.map(c => c.nombre + " · " + c.estado).join()')" "Tecnicatura Universitaria en Programación · INACTIVO"
llamar 200 GET "/admin/carreras?texto=Medicina" "" "$ADMIN"
verificar "sin resultados: página vacía" "$(total)/$(js 'j.totalPaginas')" "0/0"
llamar 400 GET "/admin/carreras?estado=BORRADO" "" "$ADMIN"
llamar 400 GET "/admin/carreras?pagina=-1" "" "$ADMIN"

titulo "CU19 Dar de alta carrera"
llamar 400 POST /admin/carreras '{"nombre":"   "}' "$ADMIN"
debe_decir '"nombre":"Este campo es obligatorio."'
llamar 400 POST /admin/carreras "{\"nombre\":\"$(repetir a 151)\"}" "$ADMIN"
debe_decir '"nombre":"Máximo 150 caracteres."'
llamar 409 POST /admin/carreras '{"nombre":"  ingeniería   INDUSTRIAL "}' "$ADMIN"
debe_decir "Ya existe una carrera activa registrada con ese nombre"
paso "El nombre de una carrera inactiva puede volver a usarse (se registra como nueva)"
llamar 201 POST /admin/carreras '{"nombre":"Tecnicatura Universitaria en Programación"}' "$ADMIN"
verificar "dos carreras con ese nombre, una activa" \
    "$(sql "SELECT string_agg(estado, ',' ORDER BY id) FROM carrera WHERE nombre = 'Tecnicatura Universitaria en Programación'")" "INACTIVO,ACTIVO"
llamar 201 POST /admin/carreras '{"nombre":"  Licenciatura   en Administración Rural "}' "$ADMIN"
LAR=$(id_carrera 'Licenciatura en Administración Rural')
verificar "se guarda sin espacios sobrantes y activa" "$(sql "SELECT estado FROM carrera WHERE id = $LAR")" "ACTIVO"

titulo "CU20 Modificar carrera"
llamar 409 PUT "/admin/carreras/$LAR" '{"nombre":"Ingeniería Civil"}' "$ADMIN"
debe_decir "Ya existe otra carrera activa registrada con ese nombre"
llamar 204 PUT "/admin/carreras/$LAR" '{"nombre":"licenciatura en administración rural"}' "$ADMIN"
verificar "su propio nombre no cuenta como repetido" "$(sql "SELECT nombre FROM carrera WHERE id = $LAR")" "licenciatura en administración rural"
llamar 204 PUT "/admin/carreras/$LAR" '{"nombre":"Licenciatura en Gestión Rural"}' "$ADMIN"
verificar "nombre modificado" "$(sql "SELECT nombre FROM carrera WHERE id = $LAR")" "Licenciatura en Gestión Rural"
llamar 400 PUT "/admin/carreras/$LAR" '{"nombre":""}' "$ADMIN"
llamar 422 PUT "/admin/carreras/$TEC" '{"nombre":"Tecnicatura renovada"}' "$ADMIN"
debe_decir "La carrera seleccionada se encuentra inactiva."
llamar 404 PUT /admin/carreras/999999 '{"nombre":"No existe"}' "$ADMIN"
llamar 400 PUT /admin/carreras/abc '{"nombre":"No existe"}' "$ADMIN"

titulo "CU21 Desactivar carrera"
llamar 204 POST "/admin/carreras/$LAR/desactivacion" "" "$ADMIN"
verificar "queda inactiva" "$(sql "SELECT estado FROM carrera WHERE id = $LAR")" "INACTIVO"
llamar 422 POST "/admin/carreras/$LAR/desactivacion" "" "$ADMIN"
llamar 404 POST /admin/carreras/999999/desactivacion "" "$ADMIN"

paso "Listas completas de los selects (D17)"
llamar 200 GET /admin/carreras/activas "" "$ADMIN"
verificar "carreras activas" "$(nombres)" \
    "Ingeniería Civil | Ingeniería Eléctrica | Ingeniería en Sistemas de Información | Ingeniería Industrial | Tecnicatura Universitaria en Programación"
llamar 200 GET /admin/carreras/todas "" "$ADMIN"
verificar "todas las carreras" "$(largo)" "$(sql 'SELECT count(*) FROM carrera')"

# =====================================================================================
titulo "CU22 Consultar materias registradas"
llamar 200 GET "/admin/materias?idCarrera=$ISI" "" "$ADMIN"
verificar "materias de ISI" "$(total)" "$(sql "SELECT count(*) FROM carrera_materia WHERE id_carrera = $ISI")"
verificar "10 por página" "$(js 'j.elementos.length + "/" + j.totalPaginas')" "10/3"
llamar 200 GET "/admin/materias?texto=probabilidad" "" "$ADMIN"
verificar "carreras asociadas, por nombre" "$(js 'j.elementos[0].carreras.join(" | ")')" "Ingeniería en Sistemas de Información | Ingeniería Industrial"
llamar 200 GET "/admin/materias?estado=INACTIVO" "" "$ADMIN"
verificar "materias inactivas" "$(js 'j.elementos.map(m => m.nombre).join()')" "Sistemas de Gestión"
llamar 200 GET "/admin/materias?idCarrera=$CIVIL" "" "$ADMIN"
verificar "carrera sin materias: página vacía" "$(total)" "0"

titulo "CU23 Dar de alta materia"
llamar 409 POST /admin/materias '{"nombre":"bases de datos"}' "$ADMIN"
debe_decir "Ya existe una materia activa registrada con ese nombre"
llamar 400 POST /admin/materias "{\"nombre\":\"\",\"descripcion\":\"$(repetir x 501)\"}" "$ADMIN"
verificar "errores por campo, en orden" "$(js 'Object.entries(j.errores).map(e => e.join(": ")).join(" | ")')" \
    "nombre: Este campo es obligatorio. | descripcion: Máximo 500 caracteres."
llamar 201 POST /admin/materias '{"nombre":"Robótica Educativa","descripcion":"   "}' "$ADMIN"
IA=$(id_materia 'Robótica Educativa')
verificar "descripción en blanco: no se guarda" "$(sql "SELECT coalesce(descripcion, '(nula)') || ' · ' || estado FROM materia WHERE id = $IA")" "(nula) · ACTIVO"
llamar 201 POST /admin/materias '{"nombre":"Sistemas de Gestión","descripcion":"Nueva versión"}' "$ADMIN"
verificar "una materia inactiva no impide el nombre" "$(sql "SELECT count(*) FROM materia WHERE nombre = 'Sistemas de Gestión'")" "2"

titulo "CU24 Modificar materia"
llamar 409 PUT "/admin/materias/$IA" '{"nombre":"Física II"}' "$ADMIN"
debe_decir "Ya existe otra materia activa registrada con ese nombre"
llamar 204 PUT "/admin/materias/$IA" '{"nombre":"Robótica Educativa","descripcion":"Aprendizaje automático y redes neuronales."}' "$ADMIN"
verificar "descripción modificada" "$(sql "SELECT descripcion FROM materia WHERE id = $IA")" "Aprendizaje automático y redes neuronales."
llamar 422 PUT "/admin/materias/$SG" '{"nombre":"Sistemas de Gestión I"}' "$ADMIN"
debe_decir "La materia seleccionada se encuentra inactiva."
llamar 404 PUT /admin/materias/999999 '{"nombre":"No existe"}' "$ADMIN"

titulo "CU25 Desactivar materia"
llamar 204 POST "/admin/materias/$IA/desactivacion" "" "$ADMIN"
verificar "queda inactiva" "$(sql "SELECT estado FROM materia WHERE id = $IA")" "INACTIVO"
llamar 422 POST "/admin/materias/$IA/desactivacion" "" "$ADMIN"
llamar 200 GET /admin/materias/activas "" "$ADMIN"
verificar "materias activas (D14)" "$(largo)" "$(sql "SELECT count(*) FROM materia WHERE estado = 'ACTIVO'")"

# =====================================================================================
titulo "CU26 Consultar docentes"
llamar 200 GET /admin/docentes "" "$ADMIN"
verificar "por apellido" "$(js 'j.elementos.map(d => d.apellido).join(" | ")')" \
    "Acosta | Benítez | Ferreyra | Gómez | Medina | Paredes | Ríos | Villalba"
llamar 200 GET "/admin/docentes?texto=G%C3%93" "" "$ADMIN"
verificar "apellido parcial con tilde" "$(js 'j.elementos.map(d => d.dni).join()')" "$GOMEZ"
llamar 200 GET "/admin/docentes?dni=$BENITEZ&estado=INACTIVO" "" "$ADMIN"
verificar "DNI exacto e inactivo" "$(js 'j.elementos.map(d => d.apellido + " · " + d.estado).join()')" "Benítez · INACTIVO"
llamar 400 GET "/admin/docentes?dni=123" "" "$ADMIN"
debe_decir "Ingresá 8 dígitos, sin puntos."

titulo "CU27 Dar de alta docente"
llamar 400 POST /admin/docentes '{"dni":"12.345.678","nombre":"Ana3","apellido":""}' "$ADMIN"
verificar "errores por campo, en orden" "$(js 'Object.entries(j.errores).map(e => e.join(": ")).join(" | ")')" \
    "dni: Ingresá 8 dígitos, sin puntos. | nombre: Solo letras y espacios, hasta 100 caracteres. | apellido: Este campo es obligatorio."
llamar 400 POST /admin/docentes "{\"dni\":\"30111222\",\"nombre\":\"$(repetir a 101)\",\"apellido\":\"Núñez\"}" "$ADMIN"
llamar 409 POST /admin/docentes "{\"dni\":\"$BENITEZ\",\"nombre\":\"Raúl\",\"apellido\":\"Benítez\"}" "$ADMIN"
debe_decir "Ya existe un docente registrado con el DNI ingresado. Si se encuentra inactivo, podés reactivarlo desde la consulta de docentes"
llamar 201 POST /admin/docentes '{"dni":"30111222","nombre":"  María   José ","apellido":"Núñez"}' "$ADMIN"
verificar "nombre sin espacios sobrantes, activo" "$(sql "SELECT nombre || ' ' || apellido || ' · ' || estado FROM docente WHERE dni = '30111222'")" "María José Núñez · ACTIVO"

titulo "CU28 Modificar docente"
llamar 204 PUT /admin/docentes/30111222 '{"dni":"99999999","nombre":"María","apellido":"Núñez Paz"}' "$ADMIN"
verificar "nombre modificado; el DNI no cambia" "$(sql "SELECT nombre || ' ' || apellido FROM docente WHERE dni = '30111222'")" "María Núñez Paz"
llamar 400 PUT /admin/docentes/30111222 '{"nombre":"","apellido":"Núñez"}' "$ADMIN"
llamar 422 PUT "/admin/docentes/$BENITEZ" '{"nombre":"Raúl","apellido":"Benítez"}' "$ADMIN"
debe_decir "El docente se encuentra inactivo."
llamar 404 PUT /admin/docentes/12345678 '{"nombre":"Nadie","apellido":"Nadie"}' "$ADMIN"

titulo "CU29 Desactivar docente: también sus asignaciones activas (D18)"
verificar "Gómez tiene asignaciones activas" "$(sql "SELECT count(*) FROM asignacion_docente WHERE dni_docente = '$GOMEZ' AND estado = 'ACTIVO'")" "2"
OPINIONES_GOMEZ=$(sql "SELECT count(*) FROM opinion WHERE dni_docente = '$GOMEZ'")
llamar 204 POST "/admin/docentes/$GOMEZ/desactivacion" "" "$ADMIN"
verificar "docente inactivo" "$(sql "SELECT estado FROM docente WHERE dni = '$GOMEZ'")" "INACTIVO"
verificar "asignaciones activas" "$(sql "SELECT count(*) FROM asignacion_docente WHERE dni_docente = '$GOMEZ' AND estado = 'ACTIVO'")" "0"
verificar "fecha de baja de hoy" "$(sql "SELECT count(*) FROM asignacion_docente WHERE dni_docente = '$GOMEZ' AND fecha_baja = current_date")" "2"
verificar "sus opiniones se conservan" "$(sql "SELECT count(*) FROM opinion WHERE dni_docente = '$GOMEZ'")" "$OPINIONES_GOMEZ"
llamar 200 GET "/opiniones/docentes?idCarrera=$ISI&idMateria=$BD" "" "$CAMILA"
verificar "ya no se puede opinar sobre él (CU09)" "$(js 'j.map(d => d.apellido).join(" | ")')" "Acosta | Ferreyra"
llamar 422 POST "/admin/docentes/$GOMEZ/desactivacion" "" "$ADMIN"
llamar 404 POST /admin/docentes/12345678/desactivacion "" "$ADMIN"

titulo "CU37 Reactivar docente"
llamar 204 POST "/admin/docentes/$GOMEZ/reactivacion" "" "$ADMIN"
verificar "docente activo" "$(sql "SELECT estado FROM docente WHERE dni = '$GOMEZ'")" "ACTIVO"
verificar "sus asignaciones anteriores siguen inactivas" "$(sql "SELECT count(*) FROM asignacion_docente WHERE dni_docente = '$GOMEZ' AND estado = 'ACTIVO'")" "0"
llamar 422 POST "/admin/docentes/$GOMEZ/reactivacion" "" "$ADMIN"
debe_decir "El docente ya se encuentra activo."
llamar 200 GET /admin/docentes/activos "" "$ADMIN"
verificar "docentes activos (D16)" "$(largo)" "$(sql "SELECT count(*) FROM docente WHERE estado = 'ACTIVO'")"

# =====================================================================================
titulo "CU30 Asociar materia a carrera"
llamar 400 POST /admin/plan-estudio '{}' "$ADMIN"
verificar "campos obligatorios" "$(js 'Object.keys(j.errores).join()')" "idCarrera,idMateria,anioPlan"
llamar 400 POST /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$FIS,\"anioPlan\":6}" "$ADMIN"
debe_decir '"anioPlan":"Elegí un año del 1 al 5."'
llamar 409 POST /admin/plan-estudio "{\"idCarrera\":$ISI,\"idMateria\":$BD,\"anioPlan\":2}" "$ADMIN"
debe_decir "La materia ya se encuentra asociada a la carrera seleccionada"
llamar 422 POST /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$IA,\"anioPlan\":2}" "$ADMIN"
debe_decir "La materia seleccionada se encuentra inactiva."
llamar 422 POST /admin/plan-estudio "{\"idCarrera\":$TEC,\"idMateria\":$FIS,\"anioPlan\":2}" "$ADMIN"
debe_decir "La carrera seleccionada se encuentra inactiva."
llamar 404 POST /admin/plan-estudio "{\"idCarrera\":999999,\"idMateria\":$FIS,\"anioPlan\":2}" "$ADMIN"
llamar 201 POST /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$FIS,\"anioPlan\":1}" "$ADMIN"
llamar 201 POST /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$PYE,\"anioPlan\":2}" "$ADMIN"

titulo "CU31 Modificar asociación carrera-materia"
llamar 200 GET "/admin/plan-estudio/carreras/$CIVIL" "" "$ADMIN"
verificar "asociaciones por año" "$(js 'j.map(a => a.anioPlan + " " + a.materia).join(" | ")')" "1 Física II | 2 Probabilidad y Estadística"
llamar 422 GET "/admin/plan-estudio/carreras/$ELEC" "" "$ADMIN"
debe_decir "La carrera seleccionada no posee materias asociadas"
llamar 422 GET "/admin/plan-estudio/carreras/$TEC" "" "$ADMIN"
llamar 404 GET /admin/plan-estudio/carreras/999999 "" "$ADMIN"
llamar 204 PUT /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$FIS,\"anioPlan\":3}" "$ADMIN"
verificar "año modificado" "$(sql "SELECT anio_plan FROM carrera_materia WHERE id_carrera = $CIVIL AND id_materia = $FIS")" "3"
llamar 400 PUT /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$FIS,\"anioPlan\":0}" "$ADMIN"
debe_decir '"anioPlan":"Este campo es obligatorio."'
llamar 404 PUT /admin/plan-estudio "{\"idCarrera\":$CIVIL,\"idMateria\":$BD,\"anioPlan\":3}" "$ADMIN"
debe_decir "La materia seleccionada no está asociada a la carrera."
paso "Materias activas de una carrera (D9)"
llamar 200 GET "/admin/plan-estudio/carreras/$ISI/materias-activas" "" "$ADMIN"
verificar "solo materias activas" "$(largo)" \
    "$(sql "SELECT count(*) FROM carrera_materia cm JOIN materia m ON m.id = cm.id_materia WHERE cm.id_carrera = $ISI AND m.estado = 'ACTIVO'")"
verificar "por nombre" "$(js 'j.slice(0, 3).map(a => a.materia).join(" | ")')" \
    "$(sql "SELECT string_agg(nombre, ' | ' ORDER BY nombre) FROM (SELECT m.nombre FROM carrera_materia cm JOIN materia m ON m.id = cm.id_materia WHERE cm.id_carrera = $ISI AND m.estado = 'ACTIVO' ORDER BY m.nombre LIMIT 3) t")"
llamar 422 GET "/admin/plan-estudio/carreras/$ELEC/materias-activas" "" "$ADMIN"
debe_decir "La carrera seleccionada no posee materias activas disponibles"

# =====================================================================================
titulo "CU32 Registrar materia en curso de alumno"
llamar 400 GET /admin/materias-en-curso/alumnos/0 "" "$ADMIN"
debe_decir '"legajo":"Ingresá un número entero de 1 a 99999."'
llamar 404 GET /admin/materias-en-curso/alumnos/21877 "" "$ADMIN"
debe_decir "No se encontró un alumno activo con el legajo ingresado"
llamar 404 GET /admin/materias-en-curso/alumnos/99999 "" "$ADMIN"
llamar 200 GET /admin/materias-en-curso/alumnos/024817 "" "$ADMIN"
verificar "legajo con cero a la izquierda; carreras activas del alumno" "$(js 'j.legajo + " " + j.apellido + ", " + j.nombre + " · " + j.carreras.join(" | ")')" \
    "24817 Herrera, Camila · Ingeniería en Sistemas de Información | Ingeniería Industrial"
llamar 400 POST /admin/materias-en-curso '{}' "$ADMIN"
verificar "campos obligatorios" "$(js 'Object.keys(j.errores).join()')" "legajo,idCarrera,idMateria"
llamar 409 POST /admin/materias-en-curso "{\"legajo\":24817,\"idCarrera\":$ISI,\"idMateria\":$BD}" "$ADMIN"
debe_decir "La materia ya se encuentra registrada como en curso para el alumno"
llamar 422 POST /admin/materias-en-curso "{\"legajo\":24817,\"idCarrera\":$CIVIL,\"idMateria\":$FIS}" "$ADMIN"
debe_decir "La carrera seleccionada no es una carrera activa del alumno."
llamar 422 POST /admin/materias-en-curso "{\"legajo\":24817,\"idCarrera\":$ISI,\"idMateria\":$SG}" "$ADMIN"
debe_decir "La materia seleccionada no es una materia activa de la carrera."
llamar 404 POST /admin/materias-en-curso "{\"legajo\":21877,\"idCarrera\":$ISI,\"idMateria\":$ASI}" "$ADMIN"
llamar 201 POST /admin/materias-en-curso "{\"legajo\":24817,\"idCarrera\":$ISI,\"idMateria\":$ASI}" "$ADMIN"
llamar 200 GET /opiniones/materias-en-curso "" "$CAMILA"
verificar "Camila ya puede opinar sobre Análisis (CU09)" "$(js 'j.some(m => m.materia === "Análisis de Sistemas de Información")')" "true"

titulo "CU33 Quitar materia en curso de alumno"
llamar 200 GET /admin/materias-en-curso/alumnos/24817/materias "" "$ADMIN"
verificar "materias en curso, por carrera y materia" "$(js 'j.map(m => m.materia).join(" | ")')" \
    "Análisis de Sistemas de Información | Bases de Datos | Comunicación de Datos | Diseño de Sistemas de Información | Probabilidad y Estadística"
ID_ASI=$(js 'j.find(m => m.materia === "Análisis de Sistemas de Información").id')
OPINIONES_CAMILA=$(sql "SELECT count(*) FROM opinion WHERE legajo_alumno = 24817")
llamar 204 DELETE "/admin/materias-en-curso/$ID_ASI" "" "$ADMIN"
llamar 404 DELETE "/admin/materias-en-curso/$ID_ASI" "" "$ADMIN"
verificar "quedan 4 materias en curso" "$(sql "SELECT count(*) FROM materia_en_curso WHERE legajo_alumno = 24817")" "4"
verificar "sus opiniones no cambian" "$(sql "SELECT count(*) FROM opinion WHERE legajo_alumno = 24817")" "$OPINIONES_CAMILA"
SIN_CURSADA=$(sql "SELECT min(a.legajo) FROM alumno a WHERE a.estado = 'ACTIVO' AND NOT EXISTS (SELECT 1 FROM materia_en_curso m WHERE m.legajo_alumno = a.legajo)")
llamar 422 GET "/admin/materias-en-curso/alumnos/$SIN_CURSADA/materias" "" "$ADMIN"
debe_decir "El alumno no posee materias en curso"

# =====================================================================================
titulo "CU34 Asignar docente a materia"
ASIG_GOMEZ_BD=$(sql "SELECT count(*) FROM asignacion_docente ad JOIN carrera_materia cm ON cm.id = ad.id_carrera_materia WHERE ad.dni_docente = '$GOMEZ' AND cm.id_carrera = $ISI AND cm.id_materia = $BD")
llamar 400 POST /admin/asignaciones '{}' "$ADMIN"
verificar "campos obligatorios" "$(js 'Object.keys(j.errores).join()')" "idCarrera,idMateria,dniDocente"
llamar 201 POST /admin/asignaciones "{\"dniDocente\":\"$MEDINA\",\"idCarrera\":$ISI,\"idMateria\":$BD}" "$ADMIN"
llamar 409 POST /admin/asignaciones "{\"dniDocente\":\"$MEDINA\",\"idCarrera\":$ISI,\"idMateria\":$BD}" "$ADMIN"
debe_decir "El docente ya se encuentra asignado a esta materia en la carrera seleccionada"
llamar 422 POST /admin/asignaciones "{\"dniDocente\":\"$BENITEZ\",\"idCarrera\":$ISI,\"idMateria\":$BD}" "$ADMIN"
debe_decir "El docente se encuentra inactivo."
llamar 422 POST /admin/asignaciones "{\"dniDocente\":\"$MEDINA\",\"idCarrera\":$ISI,\"idMateria\":$SG}" "$ADMIN"
llamar 422 POST /admin/asignaciones "{\"dniDocente\":\"$MEDINA\",\"idCarrera\":$ELEC,\"idMateria\":$BD}" "$ADMIN"
llamar 404 POST /admin/asignaciones "{\"dniDocente\":\"12345678\",\"idCarrera\":$ISI,\"idMateria\":$BD}" "$ADMIN"
paso "Reasignar a Gómez (desactivado y reactivado en CU29 y CU37): se registra una asignación nueva"
llamar 201 POST /admin/asignaciones "{\"dniDocente\":\"$GOMEZ\",\"idCarrera\":$ISI,\"idMateria\":$BD}" "$ADMIN"
verificar "asignaciones de Gómez en Bases de Datos (activas/total)" \
    "$(sql "SELECT count(*) FILTER (WHERE ad.estado = 'ACTIVO') || '/' || count(*) FROM asignacion_docente ad JOIN carrera_materia cm ON cm.id = ad.id_carrera_materia WHERE ad.dni_docente = '$GOMEZ' AND cm.id_carrera = $ISI AND cm.id_materia = $BD")" "1/$((ASIG_GOMEZ_BD + 1))"
llamar 200 GET "/mis-opiniones?idCarrera=$ISI" "" "$CAMILA"
verificar "la opinión de Camila sobre Gómez vuelve a ser modificable (CU35, obs.)" \
    "$(js 'j.filter(o => o.materia === "Bases de Datos" && o.docente.startsWith("Gómez")).map(o => o.modificable).join()')" "true"

titulo "CU35 Desactivar asignación docente"
llamar 200 GET "/admin/asignaciones?idCarrera=$ISI&idMateria=$BD" "" "$ADMIN"
verificar "asignaciones activas, por apellido" "$(js 'j.map(a => a.docente).join(" | ")')" \
    "Acosta, Julieta | Ferreyra, Martín | Gómez, Laura | Medina, Carolina"
ID_MEDINA=$(js "j.find(a => a.dniDocente === '$MEDINA').id")
llamar 204 POST "/admin/asignaciones/$ID_MEDINA/desactivacion" "" "$ADMIN"
verificar "inactiva con fecha de baja de hoy" "$(sql "SELECT estado || ' ' || (fecha_baja = current_date) FROM asignacion_docente WHERE id = $ID_MEDINA")" "INACTIVO true"
llamar 422 POST "/admin/asignaciones/$ID_MEDINA/desactivacion" "" "$ADMIN"
debe_decir "La asignación ya se encuentra inactiva."
llamar 404 POST /admin/asignaciones/999999/desactivacion "" "$ADMIN"
llamar 422 GET "/admin/asignaciones?idCarrera=$ISI&idMateria=$FIS" "" "$ADMIN"
debe_decir "No hay docentes asignados a esta materia"
llamar 400 GET "/admin/asignaciones?idCarrera=$ISI" "" "$ADMIN"

# =====================================================================================
titulo "CU14 Consultar alumnos"
llamar 200 GET /admin/alumnos "" "$ADMIN"
verificar "sin criterios: todos, 10 por página" "$(js 'j.totalElementos + " en " + j.totalPaginas + " páginas, " + j.elementos.length + " en la primera"')" \
    "$(sql 'SELECT count(*) FROM alumno') en 2 páginas, 10 en la primera"
verificar "por apellido" "$(js 'j.elementos.slice(0, 3).map(a => a.apellido).join(" | ")')" "Benavídez | Cabrera | Díaz"
llamar 200 GET "/admin/alumnos?pagina=1" "" "$ADMIN"
verificar "segunda página" "$(js 'j.elementos.length')" "$(( $(sql 'SELECT count(*) FROM alumno') - 10 ))"
llamar 200 GET "/admin/alumnos?apellido=HER" "" "$ADMIN"
verificar "apellido parcial" "$(js 'j.elementos.map(a => a.legajo + " " + a.carreras.join(" + ")).join()')" \
    "24817 Ingeniería en Sistemas de Información + Ingeniería Industrial"
llamar 200 GET "/admin/alumnos?idCarrera=$IND&estado=ACTIVO" "" "$ADMIN"
verificar "por carrera" "$(total)" "$(sql "SELECT count(*) FROM alumno_carrera WHERE id_carrera = $IND")"
llamar 200 GET "/admin/alumnos?estado=INACTIVO&dni=42566310" "" "$ADMIN"
verificar "DNI e inactivo" "$(js 'j.elementos.map(a => a.legajo + " " + a.estado).join()')" "21877 INACTIVO"
llamar 200 GET "/admin/alumnos?legajo=01000" "" "$ADMIN"
verificar "sin resultados" "$(total)" "0"
llamar 400 GET "/admin/alumnos?legajo=abc" "" "$ADMIN"
debe_decir '"legajo":"El valor ingresado no tiene el formato correcto."'
llamar 400 GET "/admin/alumnos?legajo=100000" "" "$ADMIN"
debe_decir '"legajo":"Ingresá un número entero de 1 a 99999."'

titulo "CU15 Dar de alta alumno"
llamar 400 POST /admin/alumnos '{"legajo":0,"dni":"12","nombre":"Ana1","apellido":"","correoInstitucional":"ana@gmail.com","idsCarreras":[]}' "$ADMIN"
verificar "un error por campo, en el orden del formulario" "$(js 'Object.keys(j.errores).join()')" \
    "legajo,dni,nombre,apellido,correoInstitucional,idsCarreras"
debe_decir '"correoInstitucional":"Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres)."'
llamar 400 POST /admin/alumnos "{\"legajo\":26001,\"dni\":\"45123789\",\"nombre\":\"Paula\",\"apellido\":\"Rivas\",\"correoInstitucional\":\"privas@frsf.utn.edu.ar\",\"idsCarreras\":[$TEC]}" "$ADMIN"
debe_decir '"idsCarreras":"Elegí carreras activas."'
ALTA='"nombre":"Paula","apellido":"Rivas","idsCarreras":['$ISI']'
llamar 409 POST /admin/alumnos "{\"legajo\":24817,\"dni\":\"45123789\",\"correoInstitucional\":\"privas@frsf.utn.edu.ar\",$ALTA}" "$ADMIN"
debe_decir "Ya existe un alumno registrado con el mismo legajo, DNI o correo institucional. Si se encuentra inactivo, podés reactivarlo desde la consulta de alumnos"
llamar 409 POST /admin/alumnos "{\"legajo\":26001,\"dni\":\"42566310\",\"correoInstitucional\":\"privas@frsf.utn.edu.ar\",$ALTA}" "$ADMIN"
llamar 409 POST /admin/alumnos "{\"legajo\":26001,\"dni\":\"45123789\",\"correoInstitucional\":\"CHerrera@FRSF.utn.edu.ar\",$ALTA}" "$ADMIN"
llamar 201 POST /admin/alumnos "{\"legajo\":26001,\"dni\":\"45123789\",\"nombre\":\" Paula  Andrea\",\"apellido\":\"Rivas\",\"correoInstitucional\":\"PRivas@frsf.utn.edu.ar\",\"idsCarreras\":[$ISI,$ISI,$IND]}" "$ADMIN"
verificar "activo, cuenta pendiente de activación, correo en minúsculas" \
    "$(sql "SELECT nombre || ' · ' || correo_institucional || ' · ' || estado || ' · ' || estado_cuenta || ' · ' || (contrasena_hash IS NULL) FROM alumno WHERE legajo = 26001")" \
    "Paula Andrea · privas@frsf.utn.edu.ar · ACTIVO · PENDIENTE_ACTIVACION · true"
verificar "carreras sin repetir" "$(sql "SELECT count(*) FROM alumno_carrera WHERE legajo_alumno = 26001")" "2"

titulo "CU16 Modificar alumno"
paso "Preparación: una carrera que después se desactiva, para comprobar que se conserva"
llamar 201 POST /admin/carreras '{"nombre":"Carrera Temporal"}' "$ADMIN"
TMP=$(id_carrera 'Carrera Temporal')
DATOS_CAMILA='"nombre":"Camila","apellido":"Herrera","correoInstitucional":"cherrera@frsf.utn.edu.ar"'
llamar 204 PUT /admin/alumnos/24817 "{$DATOS_CAMILA,\"idsCarreras\":[$ISI,$IND,$TMP]}" "$ADMIN"
llamar 204 POST "/admin/carreras/$TMP/desactivacion" "" "$ADMIN"
paso "Se quita Industrial: se quitan sus materias en curso de esa carrera; la carrera inactiva se conserva"
OPINIONES_CAMILA=$(sql "SELECT count(*) FROM opinion WHERE legajo_alumno = 24817")
llamar 204 PUT /admin/alumnos/24817 "{\"legajo\":1,\"dni\":\"11111111\",\"nombre\":\"Camila Belén\",\"apellido\":\"Herrera\",\"correoInstitucional\":\"cherrera@frsf.utn.edu.ar\",\"idsCarreras\":[$ISI]}" "$ADMIN"
verificar "carreras" "$(sql "SELECT string_agg(c.nombre, ' | ' ORDER BY c.nombre) FROM alumno_carrera ac JOIN carrera c ON c.id = ac.id_carrera WHERE ac.legajo_alumno = 24817")" \
    "Carrera Temporal | Ingeniería en Sistemas de Información"
verificar "materias en curso por carrera" "$(sql "SELECT string_agg(c.nombre || ': ' || n, ' | ' ORDER BY c.nombre) FROM (SELECT cm.id_carrera, count(*) n FROM materia_en_curso m JOIN carrera_materia cm ON cm.id = m.id_carrera_materia WHERE m.legajo_alumno = 24817 GROUP BY cm.id_carrera) t JOIN carrera c ON c.id = t.id_carrera")" \
    "Ingeniería en Sistemas de Información: 3"
verificar "opiniones intactas" "$(sql "SELECT count(*) FROM opinion WHERE legajo_alumno = 24817")" "$OPINIONES_CAMILA"
verificar "nombre modificado; legajo y DNI no" "$(sql "SELECT nombre || ' · ' || dni FROM alumno WHERE legajo = 24817")" "Camila Belén · 44123456"
llamar 409 PUT /admin/alumnos/24817 "{\"nombre\":\"Camila\",\"apellido\":\"Herrera\",\"correoInstitucional\":\"FLuna@frsf.utn.edu.ar\",\"idsCarreras\":[$ISI]}" "$ADMIN"
debe_decir "Ya existe otro alumno registrado con el mismo correo institucional"
llamar 400 PUT /admin/alumnos/24817 "{$DATOS_CAMILA,\"idsCarreras\":[$TMP]}" "$ADMIN"
debe_decir '"idsCarreras":"Este campo es obligatorio."'
llamar 400 PUT /admin/alumnos/24817 "{$DATOS_CAMILA,\"idsCarreras\":[$ISI,$TEC]}" "$ADMIN"
debe_decir '"idsCarreras":"Elegí carreras activas."'
llamar 422 PUT /admin/alumnos/21877 '{"nombre":"Nicolás","apellido":"Quiroga","correoInstitucional":"nquiroga@frsf.utn.edu.ar","idsCarreras":[1]}' "$ADMIN"
debe_decir "El alumno se encuentra inactivo."
llamar 404 PUT /admin/alumnos/99999 "{$DATOS_CAMILA,\"idsCarreras\":[$ISI]}" "$ADMIN"

titulo "CU17 Desactivar alumno: sin acceso, sin materias en curso, opiniones conservadas"
llamar 201 POST /admin/materias-en-curso "{\"legajo\":22964,\"idCarrera\":$ISI,\"idMateria\":$ASI}" "$ADMIN"
FEDERICO=$(token_alumno 22964 Federico2026)
llamar 200 GET /perfil "" "$FEDERICO"
OPINIONES_FEDERICO=$(sql "SELECT count(*) FROM opinion WHERE legajo_alumno = 22964")
verificar "Federico tiene materias en curso" "$(sql "SELECT count(*) > 0 FROM materia_en_curso WHERE legajo_alumno = 22964")" "t"
llamar 204 POST /admin/alumnos/22964/desactivacion "" "$ADMIN"
verificar "inactivo y sin materias en curso" "$(sql "SELECT estado || ' · ' || (SELECT count(*) FROM materia_en_curso WHERE legajo_alumno = 22964) FROM alumno WHERE legajo = 22964")" "INACTIVO · 0"
verificar "opiniones conservadas" "$(sql "SELECT count(*) FROM opinion WHERE legajo_alumno = 22964")" "$OPINIONES_FEDERICO"
llamar 401 GET /perfil "" "$FEDERICO"
paso "Su sesión se cerró (D25) y no puede volver a ingresar"
llamar 403 POST /acceso/ingreso '{"legajo":22964,"contrasena":"Federico2026"}'
debe_decir "No estás habilitado para ingresar al sistema. Comunicate con la administración"
llamar 422 POST /admin/alumnos/22964/desactivacion "" "$ADMIN"
llamar 404 POST /admin/alumnos/99999/desactivacion "" "$ADMIN"

titulo "CU38 Reactivar alumno"
llamar 204 POST /admin/alumnos/22964/reactivacion "" "$ADMIN"
verificar "activo; sus materias en curso no se recuperan" "$(sql "SELECT estado || ' · ' || (SELECT count(*) FROM materia_en_curso WHERE legajo_alumno = 22964) FROM alumno WHERE legajo = 22964")" "ACTIVO · 0"
llamar 200 POST /acceso/ingreso '{"legajo":22964,"contrasena":"Federico2026"}'
llamar 422 POST /admin/alumnos/22964/reactivacion "" "$ADMIN"
debe_decir "El alumno ya se encuentra activo."
llamar 204 POST /admin/alumnos/21877/reactivacion "" "$ADMIN"
llamar 200 POST /acceso/ingreso '{"legajo":21877,"contrasena":"Nicolas2026"}'

resultado
