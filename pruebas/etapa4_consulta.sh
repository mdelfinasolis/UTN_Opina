#!/usr/bin/env bash
# =====================================================================================
# Prueba de punta a punta de la etapa 4: CU07 Consultar materias y CU08 Consultar valoración de docente.
#
# Requisitos: base levantada (docker-compose.dev.yml), API corriendo, curl y node.
# Uso:        API=http://localhost:8080/api bash pruebas/etapa4_consulta.sh
#
# ATENCIÓN: recarga db/schema.sql y db/seed.sql (borra todos los datos).
#
# Además de los casos puntuales, compara la API con el resultado esperado calculado en SQL
# (pruebas/sql/*.sql) para TODAS las combinaciones carrera-materia y docente-materia-carrera del seed,
# y revisa que ninguna respuesta identifique a quienes opinaron (RNF01).
# =====================================================================================
source "$(dirname "$0")/comun.sh"

RESPUESTAS=$(mktemp)   # cuerpos de todas las respuestas, para el control de anonimato
trap 'rm -f "$RESPUESTAS"' EXIT
guardar() { printf '%s\n' "$CUERPO" >> "$RESPUESTAS"; }

id_carrera() { sql "SELECT id FROM carrera WHERE nombre = '$1'"; }
id_materia() { sql "SELECT id FROM materia WHERE nombre = '$1'"; }
ruta_docentes() { echo "/consultas/carreras/$1/materias/$2/docentes"; }
ruta_valoracion() { echo "/consultas/carreras/$2/materias/$3/docentes/$1/valoracion"; }

# Evalúa una expresión de JavaScript sobre la última respuesta (variable j) e imprime el resultado.
js() { node -e 'const j = JSON.parse(require("fs").readFileSync(0, "utf8")); const r = eval(process.argv[1]); console.log(typeof r === "string" ? r : JSON.stringify(r));' "$1" <<<"$CUERPO"; }

# iguales_json DESCRIPCION JSON_A JSON_B: compara dos JSON sin importar el orden de las claves.
iguales_json() {
    local r
    r=$(node -e '
const norm = (v) => Array.isArray(v) ? v.map(norm) : v && typeof v === "object"
  ? Object.keys(v).sort().reduce((o, k) => (o[k] = norm(v[k]), o), {}) : v;
const a = JSON.stringify(norm(JSON.parse(process.argv[1]))), b = JSON.stringify(norm(JSON.parse(process.argv[2])));
console.log(a === b ? "iguales" : "DISTINTOS\n      API: " + a + "\n      SQL: " + b);' "$2" "$3")
    if [ "$r" = iguales ]; then OK=$((OK + 1)); printf '   OK    %s: igual al cálculo en SQL\n' "$1"
    else FALLAS=$((FALLAS + 1)); printf '   FALLA %s: %s\n' "$1" "$r"; fi
}

esperado_docentes() { "${PSQL[@]}" -v c="$1" -v m="$2" < pruebas/sql/docentes_esperados.sql; }
esperada_valoracion() { "${PSQL[@]}" -v dni="$1" -v c="$2" -v m="$3" < pruebas/sql/valoracion_esperada.sql; }

# Agrega una opinión completa (7 respuestas) directamente en la base: el registro por la API llega en la etapa 5.
agregar_opinion() { # legajo dni idCarrera idMateria arañas(5, separadas por coma)
    sql "WITH o AS (INSERT INTO opinion (legajo_alumno, dni_docente, id_carrera_materia, fecha_registro)
                    SELECT $1, '$2', cm.id, now() FROM carrera_materia cm WHERE cm.id_carrera = $3 AND cm.id_materia = $4
                    RETURNING id)
         INSERT INTO respuesta (id_opinion, id_pregunta, valor_aranias, valor_si_no)
         SELECT o.id, p.id, CASE WHEN p.tipo = 'PUNTUACION' THEN (ARRAY[$5])[p.orden - 1] END,
                CASE WHEN p.tipo = 'SI_NO' THEN TRUE END
         FROM o CROSS JOIN pregunta p;"
}

titulo "Preparación: base con schema.sql + seed.sql"
recargar_base
ISI=$(id_carrera 'Ingeniería en Sistemas de Información'); IND=$(id_carrera 'Ingeniería Industrial')
CIVIL=$(id_carrera 'Ingeniería Civil'); ELECTRICA=$(id_carrera 'Ingeniería Eléctrica')
TUP=$(id_carrera 'Tecnicatura Universitaria en Programación')
BD=$(id_materia 'Bases de Datos'); DSI=$(id_materia 'Diseño de Sistemas de Información')
ASI=$(id_materia 'Análisis de Sistemas de Información'); PYE=$(id_materia 'Probabilidad y Estadística')
FIS=$(id_materia 'Física II'); QUI=$(id_materia 'Química General'); SG=$(id_materia 'Sistemas de Gestión')
GOMEZ=27456123; FERREYRA=25789456; PAREDES=29123789; VILLALBA=22654987; ACOSTA=31258741
BENITEZ=20147852; MEDINA=28963258; RIOS=26321478
echo "   ISI=$ISI IND=$IND Civil=$CIVIL Eléctrica=$ELECTRICA Tecnicatura=$TUP · BD=$BD DSI=$DSI ASI=$ASI PyE=$PYE"

# =====================================================================================
titulo "Acceso: CU07 y CU08 son solo para alumnos con sesión"
llamar 401 GET /consultas/carreras
debe_decir "Iniciá sesión para continuar."
TOKEN_ADMIN=$(printf '{"usuario":"admin.opina","contrasena":"Inicial2026"}' | curl -s -H 'Content-Type: application/json' --data-binary @- "$API/admin/acceso/ingreso" \
    | node -e 'console.log(JSON.parse(require("fs").readFileSync(0,"utf8")).token)')
llamar 403 GET /consultas/carreras "" "$TOKEN_ADMIN"
debe_decir "No tenés permiso para acceder a esta sección."
CAMILA=$(token_alumno 24817 Camila2026)
FEDERICO=$(token_alumno 22964 Federico2026)

# =====================================================================================
titulo "CU07 paso 2: todas las carreras, en orden alfabético, con la inactiva identificada"
llamar 200 GET /consultas/carreras "" "$CAMILA"; guardar
verificar "orden" "$(js 'j.map(c => c.nombre).join(" | ")')" \
    "Ingeniería Civil | Ingeniería Eléctrica | Ingeniería en Sistemas de Información | Ingeniería Industrial | Tecnicatura Universitaria en Programación"
verificar "estados" "$(js 'j.map(c => c.estado).join(",")')" "ACTIVO,ACTIVO,ACTIVO,ACTIVO,INACTIVO"

titulo "CU07 paso 4: materias por año del plan, en orden alfabético, con la inactiva identificada"
llamar 200 GET "/consultas/carreras/$ISI/plan" "" "$CAMILA"; guardar
verificar "años" "$(js 'j.anios.map(a => a.anio + ":" + a.materias.length).join(" ")')" "1:5 2:5 3:5 4:5 5:5"
verificar "1.º año" "$(js 'j.anios[0].materias.map(m => m.nombre).join(" | ")')" \
    "Álgebra y Geometría Analítica | Algoritmos y Estructuras de Datos | Análisis Matemático I | Arquitectura de Computadoras | Sistemas y Procesos de Negocio"
verificar "5.º año: Sistemas de Gestión inactiva" "$(js 'j.anios[4].materias.map(m => m.nombre + (m.estado === "INACTIVO" ? " (Inactiva)" : "")).join(" | ")')" \
    "Ciencia de Datos | Inteligencia Artificial | Proyecto Final | Seguridad en los Sistemas | Sistemas de Gestión (Inactiva)"
verificar "paso 6: descripción de Bases de Datos" "$(js 'j.anios[2].materias.find(m => m.nombre === "Bases de Datos").descripcion')" \
    "Modelo relacional, SQL, normalización, transacciones y bases de datos NoSQL."
verificar "materia sin descripción" "$(js 'j.anios[0].materias[0].descripcion')" "null"
paso "La carrera inactiva se puede consultar (consulta histórica, RF08)"
llamar 200 GET "/consultas/carreras/$TUP/plan" "" "$CAMILA"; guardar
verificar "Tecnicatura" "$(js 'j.carrera.estado + " · " + j.anios.map(a => a.anio + ":" + a.materias.map(m => m.nombre)).join(" · ")')" \
    "INACTIVO · 1:Algoritmos y Estructuras de Datos · 2:Bases de Datos"
paso "Alt. 4: la carrera no posee materias asociadas"
llamar 422 GET "/consultas/carreras/$CIVIL/plan" "" "$CAMILA"
debe_decir "La carrera seleccionada no posee materias registradas"
llamar 422 GET "/consultas/carreras/$ELECTRICA/plan" "" "$CAMILA"
debe_decir "La carrera seleccionada no posee materias registradas"
paso "Datos que la interfaz no envía, pero la API valida"
llamar 404 GET /consultas/carreras/9999/plan "" "$CAMILA"
debe_decir "La carrera seleccionada no existe."
llamar 400 GET /consultas/carreras/abc/plan "" "$CAMILA"

# =====================================================================================
titulo "CU07 paso 6: docentes de la materia con su scoring (mínimo de 3 opiniones)"
paso "Bases de Datos (ISI): Gómez 5 opiniones, Ferreyra 3 (justo el mínimo), Acosta 2"
llamar 200 GET "$(ruta_docentes "$ISI" "$BD")" "" "$CAMILA"; guardar
verificar "listado" "$(js 'j.map(d => d.apellidoYNombre + " " + (d.opinionesSuficientes ? d.scoringGeneral + " (" + d.cantidadOpiniones + ")" : "Sin opiniones suficientes")).join(" | ")')" \
    "Acosta, Julieta Sin opiniones suficientes | Ferreyra, Martín 3.5 (3) | Gómez, Laura 4.1 (5)"
verificar "Acosta: con 2 opiniones no se informa ni el scoring ni la cantidad" "$(js 'JSON.stringify(j[0])')" \
    '{"dniDocente":"31258741","apellidoYNombre":"Acosta, Julieta","activo":true,"scoringGeneral":null,"cantidadOpiniones":0,"opinionesSuficientes":false}'
paso "Diseño de Sistemas (ISI): Benítez está inactivo y sus opiniones siguen consultables"
llamar 200 GET "$(ruta_docentes "$ISI" "$DSI")" "" "$CAMILA"; guardar
verificar "listado" "$(js 'j.map(d => d.apellidoYNombre + (d.activo ? "" : " (Inactivo)") + " " + d.scoringGeneral).join(" | ")')" \
    "Benítez, Hugo (Inactivo) 3.7 | Medina, Carolina 4.1 | Paredes, Sofía 4.6"
paso "Análisis de Sistemas (ISI): Ferreyra, desasignado y vuelto a asignar, aparece una sola vez"
llamar 200 GET "$(ruta_docentes "$ISI" "$ASI")" "" "$CAMILA"; guardar
verificar "listado" "$(js 'j.map(d => d.apellidoYNombre + " " + d.cantidadOpiniones).join(" | ")')" "Ferreyra, Martín 3 | Ríos, Pablo 0"
paso "Probabilidad y Estadística: Villalba (asignación inactiva) sigue en ISI; las opiniones se cuentan por carrera"
llamar 200 GET "$(ruta_docentes "$ISI" "$PYE")" "" "$CAMILA"; guardar
verificar "ISI" "$(js 'j.map(d => d.apellidoYNombre + " " + (d.opinionesSuficientes ? d.scoringGeneral : "sin")).join(" | ")')" \
    "Gómez, Laura sin | Medina, Carolina sin | Villalba, Ricardo 2.7"
llamar 200 GET "$(ruta_docentes "$IND" "$PYE")" "" "$CAMILA"; guardar
verificar "Industrial: Medina tiene 1 + 2 opiniones en dos carreras, pero 2 en esta" "$(js 'j.map(d => d.apellidoYNombre + " " + d.opinionesSuficientes).join(" | ")')" \
    "Medina, Carolina false"
paso "Sin docentes asociados: lista vacía (el frontend muestra «No hay docentes asociados a esta materia»)"
llamar 200 GET "$(ruta_docentes "$ISI" "$FIS")" "" "$CAMILA"
verificar "Física II" "$CUERPO" "[]"
llamar 200 GET "$(ruta_docentes "$ISI" "$SG")" "" "$CAMILA"
verificar "Sistemas de Gestión (inactiva)" "$CUERPO" "[]"
paso "Materia que no pertenece a la carrera y carrera inexistente"
llamar 404 GET "$(ruta_docentes "$ISI" "$QUI")" "" "$CAMILA"
debe_decir "La materia seleccionada no pertenece a la carrera."
llamar 404 GET "$(ruta_docentes 9999 "$BD")" "" "$CAMILA"

# =====================================================================================
titulo "CU08: valoración del docente"
paso "Gómez en Bases de Datos (5 opiniones; una de alguien que respondió que no fue su profesora)"
llamar 200 GET "$(ruta_valoracion $GOMEZ "$ISI" "$BD")" "" "$CAMILA"; guardar
verificar "encabezado" "$(js 'j.docente + " · " + j.materia + " · " + j.carrera + " · " + j.scoringGeneral + " · " + j.cantidadOpiniones + " opiniones"')" \
    "Gómez, Laura · Bases de Datos · Ingeniería en Sistemas de Información · 4.1 · 5 opiniones"
verificar "características" "$(js 'j.caracteristicas.map(c => c.nombre + " " + c.promedio + " [" + c.cantidadPorPuntuacion + "]").join(" | ")')" \
    "Claridad al explicar 4.2 [0,0,1,2,2] | Trato y predisposición 4.4 [0,0,0,3,2] | Dinámica de las clases 4 [0,0,1,3,1] | Adecuación de las explicaciones 4.4 [0,0,0,3,2] | Nivel de exigencia 3.6 [0,0,2,3,0]"
verificar "preguntas Sí/No" "$(js 'j.preguntasSiNo.map(p => p.cantidadSi + " Sí / " + p.cantidadNo + " No").join(" | ")')" "4 Sí / 1 No | 4 Sí / 1 No"
paso "Ferreyra en Bases de Datos: justo 3 opiniones"
llamar 200 GET "$(ruta_valoracion $FERREYRA "$ISI" "$BD")" "" "$CAMILA"; guardar
verificar "scoring" "$(js 'j.scoringGeneral + " (" + j.cantidadOpiniones + ")"')" "3.5 (3)"
paso "Menos de 3 opiniones: solo el mensaje, sin ningún dato parcial"
llamar 422 GET "$(ruta_valoracion $ACOSTA "$ISI" "$BD")" "" "$CAMILA"; guardar
debe_decir "Aún no hay suficientes opiniones para mostrar una valoración"
verificar "claves de la respuesta" "$(js 'Object.keys(j).sort().join(",")')" "errores,estado,fecha,mensaje"
llamar 422 GET "$(ruta_valoracion $RIOS "$ISI" "$ASI")" "" "$CAMILA"          # 1 opinión
llamar 422 GET "$(ruta_valoracion $GOMEZ "$ISI" "$PYE")" "" "$CAMILA"         # 0 opiniones
llamar 422 GET "$(ruta_valoracion $MEDINA "$ISI" "$PYE")" "" "$CAMILA"        # 1 en ISI
llamar 422 GET "$(ruta_valoracion $MEDINA "$IND" "$PYE")" "" "$CAMILA"        # 2 en Industrial
debe_decir "Aún no hay suficientes opiniones para mostrar una valoración"
paso "Docente inactivo y asignación inactiva: la valoración se sigue mostrando"
llamar 200 GET "$(ruta_valoracion $BENITEZ "$ISI" "$DSI")" "" "$CAMILA"; guardar
llamar 200 GET "$(ruta_valoracion $VILLALBA "$ISI" "$PYE")" "" "$CAMILA"; guardar
paso "Precondición: el docente debe estar asociado a la materia y carrera"
llamar 404 GET "$(ruta_valoracion $RIOS "$ISI" "$BD")" "" "$CAMILA"
debe_decir "El docente no está asociado a la materia y carrera seleccionadas."
llamar 404 GET "$(ruta_valoracion $GOMEZ "$ISI" "$QUI")" "" "$CAMILA"
llamar 400 GET "$(ruta_valoracion 123 "$ISI" "$BD")" "" "$CAMILA"
debe_decir "Ingresá 8 dígitos, sin puntos."

# =====================================================================================
titulo "Umbral de 3 opiniones en vivo: la misma combinación cruza el mínimo en los dos sentidos"
paso "Acosta en Bases de Datos: 2 → 3 opiniones (Luna agrega la tercera)"
agregar_opinion 22964 $ACOSTA "$ISI" "$BD" "4,4,3,4,3"
llamar 200 GET "$(ruta_docentes "$ISI" "$BD")" "" "$CAMILA"; guardar
# (2+3+2+2+3) + (3+2+3+2+2) + (4+4+3+4+3) = 42 arañas en 15 respuestas = 2,8
verificar "listado: Acosta ahora con scoring" "$(js 'JSON.stringify(j.find(d => d.dniDocente === "31258741"))')" \
    '{"dniDocente":"31258741","apellidoYNombre":"Acosta, Julieta","activo":true,"scoringGeneral":2.8,"cantidadOpiniones":3,"opinionesSuficientes":true}'
llamar 200 GET "$(ruta_valoracion $ACOSTA "$ISI" "$BD")" "" "$CAMILA"; guardar
verificar "valoración de Acosta" "$(js 'j.scoringGeneral + " (" + j.cantidadOpiniones + ")"')" "2.8 (3)"
paso "Ferreyra en Bases de Datos: 3 → 2 opiniones (se borra una)"
sql "DELETE FROM respuesta WHERE id_opinion = (SELECT id FROM opinion WHERE legajo_alumno = 24902 AND dni_docente = '$FERREYRA');
     DELETE FROM opinion WHERE legajo_alumno = 24902 AND dni_docente = '$FERREYRA';"
llamar 200 GET "$(ruta_docentes "$ISI" "$BD")" "" "$CAMILA"; guardar
verificar "listado: Ferreyra sin scoring" "$(js 'JSON.stringify(j.find(d => d.dniDocente === "25789456"))')" \
    '{"dniDocente":"25789456","apellidoYNombre":"Ferreyra, Martín","activo":true,"scoringGeneral":null,"cantidadOpiniones":0,"opinionesSuficientes":false}'
llamar 422 GET "$(ruta_valoracion $FERREYRA "$ISI" "$BD")" "" "$CAMILA"
debe_decir "Aún no hay suficientes opiniones para mostrar una valoración"

# =====================================================================================
titulo "Comparación con el cálculo en SQL: todas las combinaciones del seed"
paso "CU07: listado de docentes de cada carrera-materia (las que no tienen docentes dan [])"
while IFS='|' read -r c m nombre; do
    llamar 200 GET "$(ruta_docentes "$c" "$m")" "" "$CAMILA" > /dev/null; guardar
    iguales_json "docentes de $nombre" "$CUERPO" "$(esperado_docentes "$c" "$m")"
done < <(sql "SELECT cm.id_carrera, cm.id_materia, m.nombre || ' (' || regexp_replace(c.nombre, '^Ingeniería (en )?', '') || ')'
              FROM carrera_materia cm JOIN carrera c ON c.id = cm.id_carrera JOIN materia m ON m.id = cm.id_materia
              WHERE EXISTS (SELECT 1 FROM asignacion_docente a WHERE a.id_carrera_materia = cm.id)
              ORDER BY 1, 2")
paso "CU08: valoración de cada docente asociado (con 3 o más: igual al SQL; con menos: 422)"
while IFS='|' read -r dni c m n nombre; do
    if [ "$n" -ge 3 ]; then
        llamar 200 GET "$(ruta_valoracion "$dni" "$c" "$m")" "" "$CAMILA" > /dev/null; guardar
        iguales_json "valoración de $nombre ($n $( [ "$n" = 1 ] && echo opinión || echo opiniones))" "$CUERPO" "$(esperada_valoracion "$dni" "$c" "$m")"
    else
        llamar 422 GET "$(ruta_valoracion "$dni" "$c" "$m")" "" "$CAMILA" > /dev/null
        verificar "valoración de $nombre ($n $( [ "$n" = 1 ] && echo opinión || echo opiniones))" "$(js 'j.mensaje')" "Aún no hay suficientes opiniones para mostrar una valoración"
    fi
done < <(sql "SELECT DISTINCT a.dni_docente, cm.id_carrera, cm.id_materia,
                     (SELECT COUNT(*) FROM opinion o WHERE o.dni_docente = a.dni_docente AND o.id_carrera_materia = cm.id),
                     d.apellido || ' en ' || m.nombre || ' (' || regexp_replace(c.nombre, '^Ingeniería (en )?', '') || ')'
              FROM asignacion_docente a JOIN carrera_materia cm ON cm.id = a.id_carrera_materia
              JOIN docente d ON d.dni = a.dni_docente JOIN materia m ON m.id = cm.id_materia JOIN carrera c ON c.id = cm.id_carrera
              ORDER BY 5")

# =====================================================================================
titulo "Anonimato (RNF01): ninguna respuesta identifica a quienes opinaron"
paso "Las claves de todas las respuestas guardadas pertenecen a la lista permitida"
CLAVES=$(node -e '
const claves = new Set();
const recorrer = (v) => { if (Array.isArray(v)) v.forEach(recorrer); else if (v && typeof v === "object") for (const k of Object.keys(v)) { claves.add(k); recorrer(v[k]); } };
require("fs").readFileSync(process.argv[1], "utf8").split("\n").filter(Boolean).forEach(l => recorrer(JSON.parse(l)));
console.log([...claves].sort().join(","));' "$RESPUESTAS")
PERMITIDAS="activo,anio,anios,apellidoYNombre,cantidadNo,cantidadOpiniones,cantidadPorPuntuacion,cantidadSi,caracteristicas,carrera,carreras,descripcion,dniDocente,docente,errores,estado,fecha,id,materia,materias,mensaje,nombre,opinionesSuficientes,pregunta,preguntasSiNo,promedio,scoringGeneral"
verificar "claves" "$CLAVES" "$PERMITIDAS"
echo "   ($(wc -l < "$RESPUESTAS") respuestas revisadas)"
paso "Ningún legajo, DNI, apellido ni correo de un alumno aparece en esas respuestas"
ENCONTRADOS=""
while IFS='|' read -r legajo dni apellido correo; do
    for dato in "$legajo" "$dni" "$apellido" "$correo"; do
        grep -qwF -- "$dato" "$RESPUESTAS" && ENCONTRADOS+="$dato "
    done
done < <(sql "SELECT legajo, dni, apellido, correo_institucional FROM alumno")
verificar "datos de alumnos encontrados" "${ENCONTRADOS:-ninguno}" "ninguno"
verificar "alumnos revisados" "$(sql 'SELECT COUNT(*) FROM alumno')" "16"
paso "La respuesta es la misma sea quien sea el alumno que consulta (Camila opinó sobre Gómez; Federico también)"
llamar 200 GET "$(ruta_valoracion $GOMEZ "$ISI" "$BD")" "" "$CAMILA" > /dev/null; DE_CAMILA=$CUERPO
llamar 200 GET "$(ruta_valoracion $GOMEZ "$ISI" "$BD")" "" "$FEDERICO" > /dev/null
verificar "Camila y Federico reciben lo mismo" "$([ "$DE_CAMILA" = "$CUERPO" ] && echo idénticas || echo distintas)" "idénticas"

resultado
