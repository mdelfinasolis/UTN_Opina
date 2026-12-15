#!/usr/bin/env bash
# =====================================================================================
# Prueba de punta a punta de la etapa 5: CU09 Registrar opinión, CU10 Verificar opinión existente,
# CU11 Consultar opiniones propias y CU12 Modificar opinión propia.
#
# Requisitos: base levantada (docker-compose.dev.yml), API corriendo, curl y node.
# Uso:        API=http://localhost:8080/api bash pruebas/etapa5_opiniones.sh
#
# ATENCIÓN: recarga db/schema.sql y db/seed.sql (borra todos los datos).
# =====================================================================================
source "$(dirname "$0")/comun.sh"

js() { node -e 'const j = JSON.parse(require("fs").readFileSync(0, "utf8")); const r = eval(process.argv[1]); console.log(typeof r === "string" ? r : JSON.stringify(r));' "$1" <<<"$CUERPO"; }
id_carrera() { sql "SELECT id FROM carrera WHERE nombre = '$1'"; }
id_materia() { sql "SELECT id FROM materia WHERE nombre = '$1'"; }

# opinion DNI ID_CARRERA ID_MATERIA [ID_OPINION] [P1 P2 P3 P4 P5 P6 P7]  (p1 y p7: true/false/null; p2-p6: 1-5 o null)
opinion() {
    local dni=$1 c=$2 m=$3 id=${4:-null}; shift 4 2>/dev/null || shift $#
    local v=("${@:-}"); [ ${#v[@]} -lt 7 ] && v=(true 4 4 4 4 4 true)
    printf '{"idOpinion":%s,"dniDocente":"%s","idCarrera":%s,"idMateria":%s,"respuestas":[' "$id" "$dni" "$c" "$m"
    printf '{"idPregunta":1,"valorSiNo":%s},' "${v[0]}"
    for i in 1 2 3 4 5; do printf '{"idPregunta":%s,"aranias":%s},' $((i + 1)) "${v[$i]}"; done
    printf '{"idPregunta":7,"valorSiNo":%s}]}' "${v[6]}"
}
respuestas_en_base() { sql "SELECT string_agg(COALESCE(r.valor_aranias::text, CASE WHEN r.valor_si_no THEN 'Sí' ELSE 'No' END), ',' ORDER BY p.orden)
                           FROM respuesta r JOIN pregunta p ON p.id = r.id_pregunta WHERE r.id_opinion = $1"; }

titulo "Preparación: base con schema.sql + seed.sql"
recargar_base
ISI=$(id_carrera 'Ingeniería en Sistemas de Información'); IND=$(id_carrera 'Ingeniería Industrial')
BD=$(id_materia 'Bases de Datos'); DSI=$(id_materia 'Diseño de Sistemas de Información')
ASI=$(id_materia 'Análisis de Sistemas de Información'); PYE=$(id_materia 'Probabilidad y Estadística')
FIS=$(id_materia 'Física II')
GOMEZ=27456123; FERREYRA=25789456; PAREDES=29123789; BENITEZ=20147852; MEDINA=28963258
verificar "preguntas 1 a 7 con id = orden" "$(sql "SELECT string_agg((id = orden)::text, ',' ORDER BY orden) FROM pregunta")" "true,true,true,true,true,true,true"

titulo "Acceso: solo alumnos con sesión"
llamar 401 GET /opiniones/materias-en-curso
TOKEN_ADMIN=$(printf '{"usuario":"admin.opina","contrasena":"Inicial2026"}' | curl -s -H 'Content-Type: application/json' --data-binary @- "$API/admin/acceso/ingreso" \
    | node -e 'console.log(JSON.parse(require("fs").readFileSync(0,"utf8")).token)')
llamar 403 GET /mis-opiniones/carreras "" "$TOKEN_ADMIN"
CAMILA=$(token_alumno 24817 Camila2026)
FEDERICO=$(token_alumno 22964 Federico2026)
AGUSTINA=$(token_alumno 23410 Opina2026)

# =====================================================================================
titulo "CU09 paso 2: materias en curso con carrera y materia activas, por carrera y por nombre"
llamar 200 GET /opiniones/materias-en-curso "" "$CAMILA"
verificar "materias de Camila" "$(js 'j.map(m => m.carrera.replace("Ingeniería ", "") + " · " + m.materia).join(" | ")')" \
    "en Sistemas de Información · Bases de Datos | en Sistemas de Información · Comunicación de Datos | en Sistemas de Información · Diseño de Sistemas de Información | Industrial · Probabilidad y Estadística"
paso "Alt. 2: sin materias en curso (el frontend muestra «No tenés materias en curso para opinar»)"
llamar 200 GET /opiniones/materias-en-curso "" "$FEDERICO"
verificar "materias de Federico" "$CUERPO" "[]"
paso "Una materia en curso que se desactiva deja de aparecer"
sql "UPDATE materia SET estado = 'INACTIVO' WHERE id = $DSI"
llamar 200 GET /opiniones/materias-en-curso "" "$CAMILA"
verificar "sin Diseño de Sistemas" "$(js 'j.length + " · " + j.some(m => m.idMateria === '"$DSI"')')" "3 · false"
sql "UPDATE materia SET estado = 'ACTIVO' WHERE id = $DSI"

titulo "CU09 paso 5: docentes activos con asignación activa, por apellido"
llamar 200 GET "/opiniones/docentes?idCarrera=$ISI&idMateria=$BD" "" "$CAMILA"
verificar "Bases de Datos" "$(js 'j.map(d => d.apellido + ", " + d.nombre).join(" | ")')" "Acosta, Julieta | Ferreyra, Martín | Gómez, Laura"
llamar 200 GET "/opiniones/docentes?idCarrera=$ISI&idMateria=$DSI" "" "$CAMILA"
verificar "Diseño de Sistemas: sin Benítez (inactivo)" "$(js 'j.map(d => d.apellido).join(" | ")')" "Medina | Paredes"
paso "Alt. 5: sin docentes (el frontend muestra «No hay docentes disponibles para opinar en esta materia»)"
llamar 200 GET "/opiniones/docentes?idCarrera=$ISI&idMateria=$FIS" "" "$CAMILA"
verificar "Física II" "$CUERPO" "[]"
llamar 400 GET "/opiniones/docentes?idCarrera=$ISI" "" "$CAMILA"

titulo "CU10 (paso 7): verificación al elegir el docente"
llamar 200 GET "/opiniones/existe?dniDocente=$GOMEZ&idCarrera=$ISI&idMateria=$BD" "" "$CAMILA"
verificar "Camila ya opinó sobre Gómez en Bases de Datos" "$CUERPO" "true"
llamar 200 GET "/opiniones/existe?dniDocente=$FERREYRA&idCarrera=$ISI&idMateria=$BD" "" "$CAMILA"
verificar "todavía no sobre Ferreyra" "$CUERPO" "false"
llamar 400 GET "/opiniones/existe?dniDocente=123&idCarrera=$ISI&idMateria=$BD" "" "$CAMILA"
debe_decir "Ingresá 8 dígitos, sin puntos."

titulo "CU09: registrar"
paso "Alt. 7: ya existe una opinión para la combinación"
llamar 409 POST /opiniones "$(opinion $GOMEZ "$ISI" "$BD")" "$CAMILA"
debe_decir "Ya registraste una opinión sobre este docente en esta materia. Podés modificarla desde Mis opiniones"
paso "Alt. 10: preguntas sin responder (y una puntuación fuera de rango)"
llamar 400 POST /opiniones "$(opinion $FERREYRA "$ISI" "$BD" null null 5 null 4 9 4 true)" "$CAMILA"
verificar "errores por pregunta" "$(js 'JSON.stringify(j.errores)')" \
    '{"pregunta1":"Esta pregunta es obligatoria","pregunta3":"Esta pregunta es obligatoria","pregunta5":"Elegí un puntaje de 1 a 5."}'
llamar 400 POST /opiniones "{\"dniDocente\":\"$FERREYRA\",\"idCarrera\":$ISI,\"idMateria\":$BD}" "$CAMILA"
verificar "sin respuestas: las 7 son obligatorias" "$(js 'Object.keys(j.errores).join(",")')" "pregunta1,pregunta2,pregunta3,pregunta4,pregunta5,pregunta6,pregunta7"
verificar "no se guardó nada" "$(sql "SELECT COUNT(*) FROM opinion WHERE legajo_alumno = 24817")" "1"
paso "Datos que la interfaz no envía, pero la API valida"
llamar 422 POST /opiniones "$(opinion $FERREYRA "$ISI" "$ASI")" "$CAMILA"
debe_decir "La materia seleccionada no se encuentra en curso."
llamar 422 POST /opiniones "$(opinion $BENITEZ "$ISI" "$DSI")" "$CAMILA"
debe_decir "El docente no tiene una asignación activa en esta materia y carrera."
llamar 422 POST /opiniones "$(opinion $MEDINA "$ISI" "$BD")" "$CAMILA"
debe_decir "El docente no tiene una asignación activa en esta materia y carrera."
llamar 400 POST /opiniones '{"respuestas":[]}' "$CAMILA"
verificar "campos de la combinación" "$(js 'Object.keys(j.errores).join(",")')" "dniDocente,idCarrera,idMateria"
paso "Paso 11: se registra asociada internamente al alumno"
llamar 201 POST /opiniones "$(opinion $FERREYRA "$ISI" "$BD" null true 5 4 4 5 4 true)" "$CAMILA"
verificar "en la base" "$(sql "SELECT o.legajo_alumno || ' · ' || o.dni_docente || ' · ' || (o.fecha_modificacion IS NULL)
                                FROM opinion o JOIN carrera_materia cm ON cm.id = o.id_carrera_materia
                                WHERE o.legajo_alumno = 24817 AND o.dni_docente = '$FERREYRA' AND cm.id_materia = $BD")" "24817 · $FERREYRA · true"
verificar "respuestas guardadas" "$(respuestas_en_base "$(sql "SELECT id FROM opinion WHERE legajo_alumno = 24817 AND dni_docente = '$FERREYRA'")")" "Sí,5,4,4,5,4,Sí"
llamar 200 GET "/opiniones/existe?dniDocente=$FERREYRA&idCarrera=$ISI&idMateria=$BD" "" "$CAMILA"
verificar "CU10 ahora la encuentra" "$CUERPO" "true"
llamar 409 POST /opiniones "$(opinion $FERREYRA "$ISI" "$BD")" "$CAMILA"
paso "La consulta pública (CU07) ya la cuenta, sin identificar a Camila"
llamar 200 GET "/consultas/carreras/$ISI/materias/$BD/docentes" "" "$FEDERICO"
verificar "Ferreyra: 3 → 4 opiniones" "$(js 'j.find(d => d.dniDocente === "'$FERREYRA'").cantidadOpiniones')" "4"
verificar "sin datos del alumno" "$(grep -c -E 'legajo|24817|Herrera' <<<"$CUERPO")" "0"
paso "Camila opina en Industrial (Probabilidad y Estadística, Medina)"
llamar 201 POST /opiniones "$(opinion $MEDINA "$IND" "$PYE")" "$CAMILA"

# =====================================================================================
titulo "CU11: opiniones propias por carrera, año, materia y docente"
llamar 200 GET /mis-opiniones/carreras "" "$CAMILA"
verificar "carreras con opiniones de Camila" "$(js 'j.map(c => c.nombre).join(" | ")')" "Ingeniería en Sistemas de Información | Ingeniería Industrial"
llamar 200 GET "/mis-opiniones?idCarrera=$ISI" "" "$CAMILA"
verificar "opiniones en ISI" "$(js 'j.map(o => o.anioPlan + "º · " + o.materia + " · " + o.docente + (o.modificable ? " · Modificar" : "")).join(" | ")')" \
    "3º · Bases de Datos · Ferreyra, Martín · Modificar | 3º · Bases de Datos · Gómez, Laura · Modificar"
verificar "respuestas de Ferreyra en orden" "$(js 'j[0].respuestas.map(r => r.idPregunta + "=" + (r.aranias ?? (r.valorSiNo ? "Sí" : "No"))).join(",")')" "1=Sí,2=5,3=4,4=4,5=5,6=4,7=Sí"
OP_CAMILA_GOMEZ=$(js 'j[1].idOpinion')
paso "Federico: la opinión sobre Benítez (docente inactivo) no se puede modificar"
llamar 200 GET "/mis-opiniones?idCarrera=$ISI" "" "$FEDERICO"
verificar "opiniones de Federico" "$(js 'j.map(o => o.materia.split(" ")[0] + " · " + o.docente.split(",")[0] + " · " + o.modificable).join(" | ")')" \
    "Bases · Ferreyra · true | Bases · Gómez · true | Diseño · Benítez · false | Diseño · Paredes · true"
OP_FEDERICO_BENITEZ=$(js 'j.find(o => o.docente.startsWith("Benítez")).idOpinion')
paso "Alt. 2: sin opiniones (el frontend muestra «Todavía no realizaste opiniones»)"
ORTIZ=$(token_alumno 23987 Opina2026)
sql "DELETE FROM respuesta WHERE id_opinion IN (SELECT id FROM opinion WHERE legajo_alumno = 23987); DELETE FROM opinion WHERE legajo_alumno = 23987;"
llamar 200 GET /mis-opiniones/carreras "" "$ORTIZ"
verificar "carreras de Ortiz" "$CUERPO" "[]"
llamar 200 GET "/mis-opiniones?idCarrera=$IND" "" "$ORTIZ"
verificar "opiniones de Ortiz" "$CUERPO" "[]"

# =====================================================================================
titulo "CU12: modificar una opinión propia"
paso "Alt. 4: preguntas sin responder (las respuestas anteriores se mantienen)"
ANTES=$(respuestas_en_base "$OP_CAMILA_GOMEZ")
llamar 400 PUT /mis-opiniones "$(opinion $GOMEZ "$ISI" "$BD" "$OP_CAMILA_GOMEZ" true 1 null 1 1 1 null)" "$CAMILA"
verificar "errores" "$(js 'Object.keys(j.errores).join(",")')" "pregunta3,pregunta7"
verificar "respuestas sin cambios" "$(respuestas_en_base "$OP_CAMILA_GOMEZ")" "$ANTES"
paso "Paso 5: se actualiza la opinión"
llamar 204 PUT /mis-opiniones "$(opinion $GOMEZ "$ISI" "$BD" "$OP_CAMILA_GOMEZ" false 2 2 2 2 2 false)" "$CAMILA"
verificar "respuestas nuevas" "$(respuestas_en_base "$OP_CAMILA_GOMEZ")" "No,2,2,2,2,2,No"
verificar "fecha de modificación registrada" "$(sql "SELECT fecha_modificacion IS NOT NULL FROM opinion WHERE id = $OP_CAMILA_GOMEZ")" "t"
verificar "sigue siendo una sola opinión por combinación" "$(sql "SELECT COUNT(*) FROM opinion WHERE legajo_alumno = 24817 AND dni_docente = '$GOMEZ'")" "1"
llamar 200 GET "/consultas/carreras/$ISI/materias/$BD/docentes/$GOMEZ/valoracion" "" "$FEDERICO"
# Antes 103 arañas en 25 respuestas (4,1); Camila pasó de 5,4,4,5,4 (22) a 2,2,2,2,2 (10): 91/25 = 3,64 → 3,6
verificar "CU08 recalcula la valoración" "$(js 'j.scoringGeneral + " (" + j.cantidadOpiniones + ")"')" "3.6 (5)"
paso "Precondiciones: opinión de otro alumno, docente inactivo, asignación desactivada"
llamar 404 PUT /mis-opiniones "$(opinion $BENITEZ "$ISI" "$DSI" "$OP_FEDERICO_BENITEZ")" "$CAMILA"
debe_decir "La opinión seleccionada no existe."
llamar 404 PUT /mis-opiniones "$(opinion $GOMEZ "$ISI" "$BD" 999999)" "$CAMILA"
llamar 422 PUT /mis-opiniones "$(opinion $BENITEZ "$ISI" "$DSI" "$OP_FEDERICO_BENITEZ")" "$FEDERICO"
debe_decir "La opinión no puede modificarse."
sql "UPDATE asignacion_docente SET estado = 'INACTIVO', fecha_baja = CURRENT_DATE
     WHERE dni_docente = '$GOMEZ' AND id_carrera_materia = (SELECT id FROM carrera_materia WHERE id_carrera = $ISI AND id_materia = $BD)"
llamar 200 GET "/mis-opiniones?idCarrera=$ISI" "" "$CAMILA"
verificar "sin asignación activa: no se muestra «Modificar»" "$(js 'j.find(o => o.idOpinion === '"$OP_CAMILA_GOMEZ"').modificable')" "false"
llamar 422 PUT /mis-opiniones "$(opinion $GOMEZ "$ISI" "$BD" "$OP_CAMILA_GOMEZ")" "$CAMILA"
llamar 422 POST /opiniones "$(opinion $GOMEZ "$ISI" "$BD")" "$CAMILA"
paso "Observaciones: si se vuelve a asignar al docente, la opinión puede modificarse otra vez"
sql "INSERT INTO asignacion_docente (dni_docente, id_carrera_materia, fecha_alta, estado)
     SELECT '$GOMEZ', id, CURRENT_DATE, 'ACTIVO' FROM carrera_materia WHERE id_carrera = $ISI AND id_materia = $BD"
llamar 204 PUT /mis-opiniones "$(opinion $GOMEZ "$ISI" "$BD" "$OP_CAMILA_GOMEZ" true 3 3 3 3 3 true)" "$CAMILA"
paso "Agustina opinó sobre Ferreyra en Análisis de Sistemas durante su asignación anterior; la actual la habilita"
llamar 200 GET "/mis-opiniones?idCarrera=$ISI" "" "$AGUSTINA"
OP_AGUSTINA=$(js 'j.find(o => o.materia === "Análisis de Sistemas de Información").idOpinion')
verificar "modificable" "$(js 'j.find(o => o.idOpinion === '"$OP_AGUSTINA"').modificable')" "true"
llamar 204 PUT /mis-opiniones "$(opinion $FERREYRA "$ISI" "$ASI" "$OP_AGUSTINA")" "$AGUSTINA"

resultado
