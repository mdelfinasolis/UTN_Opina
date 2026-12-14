#!/usr/bin/env bash
# =====================================================================================
# Prueba de punta a punta de la etapa 7: CU36 Importar datos desde archivo.
#
# Usa los archivos de pruebas/archivos (CSV con coma, CSV de Excel en español con ";" y Windows-1252,
# y un .xlsx) y genera en pruebas/.tmp los archivos grandes (se borran al terminar).
#
# Requisitos: base levantada (docker-compose.dev.yml), API corriendo, curl y node.
# Uso:        API=http://localhost:8080/api bash pruebas/etapa7_importacion.sh
#
# ATENCIÓN: recarga db/schema.sql y db/seed.sql (borra todos los datos).
# =====================================================================================
source "$(dirname "$0")/comun.sh"

js() { node -e 'const j = JSON.parse(require("fs").readFileSync(0, "utf8")); const r = eval(process.argv[1]); console.log(typeof r === "string" ? r : JSON.stringify(r));' "$1" <<<"$CUERPO"; }
TMP=pruebas/.tmp
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP"

# subir CODIGO_ESPERADO TIPO ARCHIVO [TOKEN]: POST multipart a /admin/importaciones.
subir() {
    local esperado=$1 tipo=$2 archivo=$3 token=${4:-$ADMIN}
    local args=(-s -X POST -w $'\n%{http_code}' -H "Authorization: Bearer $token")
    [ -n "$tipo" ] && args+=(--form-string "tipo=$tipo")
    [ -n "$archivo" ] && args+=(-F "archivo=@$archivo")
    local salida
    salida=$(curl "${args[@]}" "$API/admin/importaciones")
    CODIGO=$(tail -n1 <<<"$salida")
    CUERPO=$(sed '$d' <<<"$salida")
    local marca
    if [ "$CODIGO" = "$esperado" ]; then OK=$((OK + 1)); marca="OK   "; else FALLAS=$((FALLAS + 1)); marca="FALLA (esperado $esperado)"; fi
    printf '   %s %s %s -> %s %s\n' "$marca" "${tipo:-(sin tipo)}" "${archivo:-(sin archivo)}" "$CODIGO" "$(resumir "$CUERPO")"
}
resumen() { js 'j.filasRegistradas + " registradas; rechazadas: " + j.filasRechazadas.map(f => f.numeroFila).join(",")'; }
motivo() { js "(j.filasRechazadas.find(f => f.numeroFila === $1) || {}).motivo"; }

titulo "Preparación: base con schema.sql + seed.sql"
recargar_base
llamar 200 POST /admin/acceso/ingreso '{"usuario":"admin.opina","contrasena":"Inicial2026"}'
ADMIN=$(campo token)
llamar 204 PUT /admin/acceso/contrasena-inicial '{"nuevaContrasena":"Admin2026","confirmacion":"Admin2026"}' "$ADMIN"
CAMILA=$(token_alumno 24817 Camila2026)

titulo "Acceso: solo el administrador"
subir 403 CARRERAS pruebas/archivos/carreras.csv "$CAMILA"

titulo "Alt. 4.1: tipo y archivo obligatorios, formato y tamaño"
subir 400 "" pruebas/archivos/carreras.csv
verificar "sin tipo" "$(js 'Object.entries(j.errores).map(e => e.join(": ")).join(" | ")')" "tipo: Este campo es obligatorio."
subir 400 CARRERAS ""
verificar "sin archivo" "$(js 'Object.entries(j.errores).map(e => e.join(": ")).join(" | ")')" "archivo: Este campo es obligatorio."
subir 400 PROFESORES pruebas/archivos/carreras.csv
debe_decir '"tipo"'
: > "$TMP/vacio.csv"
subir 400 CARRERAS "$TMP/vacio.csv"
debe_decir '"archivo":"Este campo es obligatorio."'
printf 'nombre\nCarrera desde txt\n' > "$TMP/carreras.txt"
subir 400 CARRERAS "$TMP/carreras.txt"
debe_decir '"archivo":"Elegí un archivo .csv o .xlsx de hasta 5 MB."'
subir 400 DOCENTES pruebas/archivos/no_es_excel.xlsx
debe_decir '"archivo":"No se pudo leer el archivo. Verificá que sea un CSV o un Excel (.xlsx) válido."'
{ echo nombre; yes 'Carrera de relleno para superar el tamaño' | head -n 140000; } > "$TMP/grande.csv"
verificar "archivo de prueba de más de 5 MB" "$(( $(wc -c < "$TMP/grande.csv") > 5 * 1024 * 1024 ))" "1"
subir 400 CARRERAS "$TMP/grande.csv"
debe_decir '"archivo":"Elegí un archivo .csv o .xlsx de hasta 5 MB."'
{ echo nombre; yes 'Carrera de relleno para superar el límite del servidor' | head -n 140000; } > "$TMP/enorme.csv"
subir 400 CARRERAS "$TMP/enorme.csv"
debe_decir '"archivo":"Elegí un archivo .csv o .xlsx de hasta 5 MB."'
verificar "no se registró ninguna carrera" "$(sql 'SELECT count(*) FROM carrera')" "5"

titulo "Alt. 5.1: faltan columnas requeridas"
ALUMNOS_ANTES=$(sql 'SELECT count(*) FROM alumno')
subir 400 ALUMNOS pruebas/archivos/faltan_columnas.csv
debe_decir "El archivo no contiene las columnas requeridas para el tipo de datos seleccionado"
verificar "columnas faltantes" "$(js 'j.errores.archivo')" "Columnas faltantes: dni, apellido, correo_institucional, carreras."
verificar "no se registró ningún alumno" "$(sql 'SELECT count(*) FROM alumno')" "$ALUMNOS_ANTES"

titulo "Carreras (CSV con coma, fila vacía y repetidas)"
subir 200 CARRERAS pruebas/archivos/carreras.csv
verificar "resumen" "$(resumen)" "2 registradas; rechazadas: 3,6"
verificar "fila 3" "$(motivo 3)" "Ya existe una carrera activa registrada con ese nombre"
verificar "fila 6 (repetida en el mismo archivo)" "$(motivo 6)" "Ya existe una carrera activa registrada con ese nombre"
verificar "carreras nuevas" "$(sql "SELECT string_agg(nombre, ' | ' ORDER BY nombre) FROM carrera WHERE id > 5")" \
    "Ingeniería Química | Licenciatura en Organización Industrial"

titulo "Materias (CSV de Excel en español: punto y coma y Windows-1252)"
subir 200 MATERIAS pruebas/archivos/materias_excel_es.csv
verificar "resumen" "$(resumen)" "2 registradas; rechazadas: 3"
verificar "tildes intactas" "$(sql "SELECT descripcion FROM materia WHERE nombre = 'Química Orgánica'")" "Compuestos del carbono y reacciones orgánicas."
verificar "descripción vacía: nula" "$(sql "SELECT coalesce(descripcion, '(nula)') FROM materia WHERE nombre = 'Termodinámica'")" "(nula)"

titulo "Docentes (Excel .xlsx: encabezado en mayúsculas, DNI numérico, fila vacía)"
subir 200 DOCENTES pruebas/archivos/docentes.xlsx
verificar "resumen (la fila vacía 4 no cuenta)" "$(resumen)" "3 registradas; rechazadas: 5,6,7"
verificar "fila 5" "$(motivo 5)" "dni: Ingresá 8 dígitos, sin puntos."
verificar "fila 6" "$(motivo 6)" "Ya existe un docente registrado con el DNI ingresado. Si se encuentra inactivo, podés reactivarlo desde la consulta de docentes"
verificar "fila 7" "$(motivo 7)" "nombre: Solo letras y espacios, hasta 100 caracteres."
verificar "DNI numérico leído sin decimales" "$(sql "SELECT nombre || ' ' || apellido FROM docente WHERE dni = '30222333'")" "Rocío Fernández"

titulo "Alumnos (carreras separadas por |, legajo con cero a la izquierda)"
subir 200 ALUMNOS pruebas/archivos/alumnos.csv
verificar "resumen" "$(resumen)" "2 registradas; rechazadas: 4,5,6,7,8,9"
verificar "fila 4" "$(motivo 4)" "legajo: Ingresá un número entero de 1 a 99999."
verificar "fila 5" "$(motivo 5)" "carreras: No existe una carrera activa llamada «Medicina»."
verificar "fila 6" "$(motivo 6)" "Ya existe un alumno registrado con el mismo legajo, DNI o correo institucional. Si se encuentra inactivo, podés reactivarlo desde la consulta de alumnos"
verificar "fila 7 (todos sus errores)" "$(motivo 7)" \
    "dni: Ingresá 8 dígitos, sin puntos. nombre: Solo letras y espacios, hasta 100 caracteres. apellido: Este campo es obligatorio. correo_institucional: Ingresá un correo del dominio @frsf.utn.edu.ar (máximo 100 caracteres)."
verificar "fila 8 (coma entre comillas)" "$(motivo 8)" "apellido: Solo letras y espacios, hasta 100 caracteres."
verificar "fila 9 (carrera inactiva)" "$(motivo 9)" "carreras: No existe una carrera activa llamada «Tecnicatura Universitaria en Programación»."
verificar "alumnos importados con sus carreras" \
    "$(sql "SELECT string_agg(a.legajo || ':' || (SELECT count(*) FROM alumno_carrera ac WHERE ac.legajo_alumno = a.legajo) || ':' || a.estado_cuenta, ' ' ORDER BY a.legajo) FROM alumno a WHERE a.legajo IN (26100, 26101)")" \
    "26100:2:PENDIENTE_ACTIVACION 26101:1:PENDIENTE_ACTIVACION"

titulo "Asociaciones carrera-materia (por nombre)"
subir 200 ASOCIACIONES pruebas/archivos/asociaciones.csv
verificar "resumen" "$(resumen)" "2 registradas; rechazadas: 4,5,6,7,8"
verificar "fila 4" "$(motivo 4)" "La materia ya se encuentra asociada a la carrera seleccionada"
verificar "fila 5" "$(motivo 5)" "anio_plan: Elegí un año del 1 al 5."
verificar "fila 6" "$(motivo 6)" "anio_plan: Elegí un año del 1 al 5."
verificar "fila 7" "$(motivo 7)" "materia: No existe una materia activa llamada «Materia Inexistente»."
verificar "fila 8" "$(motivo 8)" "carrera: No existe una carrera activa llamada «Tecnicatura Universitaria en Programación»."

titulo "Materias en curso"
subir 200 MATERIAS_EN_CURSO pruebas/archivos/materias_en_curso.csv
verificar "resumen" "$(resumen)" "1 registradas; rechazadas: 3,4,5,6"
verificar "fila 3" "$(motivo 3)" "La materia ya se encuentra registrada como en curso para el alumno"
verificar "fila 4" "$(motivo 4)" "No se encontró un alumno activo con el legajo ingresado"
verificar "fila 5" "$(motivo 5)" "La carrera seleccionada no es una carrera activa del alumno."
verificar "fila 6" "$(motivo 6)" "legajo_alumno: Ingresá un número entero de 1 a 99999."

titulo "Asignaciones docentes"
subir 200 ASIGNACIONES pruebas/archivos/asignaciones.csv
verificar "resumen" "$(resumen)" "1 registradas; rechazadas: 3,4,5,6,7"
verificar "fila 3" "$(motivo 3)" "El docente ya se encuentra asignado a esta materia en la carrera seleccionada"
verificar "fila 4" "$(motivo 4)" "El docente se encuentra inactivo."
verificar "fila 5" "$(motivo 5)" "El docente seleccionado no existe."
verificar "fila 6" "$(motivo 6)" "La materia seleccionada no es una materia activa de la carrera."
verificar "fila 7" "$(motivo 7)" "dni_docente: Ingresá 8 dígitos, sin puntos."

titulo "Lo importado se usa como lo cargado a mano"
llamar 200 GET "/admin/asignaciones?idCarrera=$(sql "SELECT id FROM carrera WHERE nombre = 'Ingeniería Civil'")&idMateria=$(sql "SELECT id FROM materia WHERE nombre = 'Física II'")" "" "$ADMIN"
verificar "docente importado, asignado por importación" "$(js 'j.map(a => a.docente).join()')" "Fernández, Rocío"
llamar 200 GET /admin/materias-en-curso/alumnos/26100/materias "" "$ADMIN"
verificar "materia en curso importada" "$(js 'j.map(m => m.carrera + " · " + m.materia).join()')" "Ingeniería en Sistemas de Información · Bases de Datos"

resultado
