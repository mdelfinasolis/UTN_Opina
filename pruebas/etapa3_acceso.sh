#!/usr/bin/env bash
# =====================================================================================
# Prueba de punta a punta de la etapa 3: CU01–CU06 y CU13 con sus flujos alternativos.
#
# Requisitos: base y Mailpit levantados (docker-compose.dev.yml), API corriendo, curl y node.
# Uso:        API=http://localhost:8080/api bash pruebas/etapa3_acceso.sh
#
# ATENCIÓN: recarga db/schema.sql y db/seed.sql (borra todos los datos) y vacía Mailpit.
# Cada llamada indica el código HTTP y el mensaje esperados; al final se informa el total.
# =====================================================================================
set -u
cd "$(dirname "$0")/.."

API=${API:-http://localhost:8080/api}
MAILPIT=${MAILPIT:-http://localhost:8025}
PSQL=(docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -q -t -A -v ON_ERROR_STOP=1)
OK=0
FALLAS=0
CODIGO=""
CUERPO=""

titulo() { printf '\n=== %s ===\n' "$*"; }
paso() { printf '\n-- %s\n' "$*"; }
sql() { "${PSQL[@]}" -c "$1"; }

# Muestra estado, mensaje y errores por campo de una respuesta JSON.
resumir() {
    node -e '
let t = require("fs").readFileSync(0, "utf8");
if (!t.trim()) { console.log("(sin cuerpo)"); process.exit(0); }
try {
  const j = JSON.parse(t);
  if (j.mensaje !== undefined) {
    const e = j.errores && Object.keys(j.errores).length ? " " + JSON.stringify(j.errores) : "";
    console.log("«" + j.mensaje + "»" + e);
  } else console.log(JSON.stringify(j).slice(0, 300));
} catch { console.log(t.slice(0, 300)); }' <<<"$1"
}

# llamar CODIGO_ESPERADO METODO RUTA [CUERPO] [TOKEN] [json|form]
llamar() {
    local esperado=$1 metodo=$2 ruta=$3 cuerpo=${4:-} token=${5:-} tipo=${6:-json}
    local args=(-s -X "$metodo" -w $'\n%{http_code}')
    [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
    if [ -n "$cuerpo" ]; then
        if [ "$tipo" = json ]; then
            # El cuerpo va por stdin: en Windows, curl recibe los argumentos en la página de códigos ANSI
            # y las tildes no llegarían como UTF-8.
            args+=(-H 'Content-Type: application/json' --data-binary @-)
        else
            args+=(--data-urlencode "$cuerpo")
        fi
    fi
    local salida
    salida=$(printf '%s' "$cuerpo" | curl "${args[@]}" "$API$ruta")
    CODIGO=$(tail -n1 <<<"$salida")
    CUERPO=$(sed '$d' <<<"$salida")
    local marca
    if [ "$CODIGO" = "$esperado" ]; then OK=$((OK + 1)); marca="OK   "; else FALLAS=$((FALLAS + 1)); marca="FALLA (esperado $esperado)"; fi
    printf '   %s %s %s -> %s %s\n' "$marca" "$metodo" "$ruta" "$CODIGO" "$(resumir "$CUERPO")"
}

# debe_decir TEXTO: la última respuesta contiene el texto exacto.
debe_decir() {
    if grep -qF -- "$1" <<<"$CUERPO"; then OK=$((OK + 1)); else FALLAS=$((FALLAS + 1)); printf '   FALLA: la respuesta no dice «%s»\n' "$1"; fi
}

# verificar DESCRIPCION VALOR_OBTENIDO VALOR_ESPERADO
verificar() {
    if [ "$2" = "$3" ]; then OK=$((OK + 1)); printf '   OK    %s: %s\n' "$1" "$2"
    else FALLAS=$((FALLAS + 1)); printf '   FALLA %s: %s (esperado %s)\n' "$1" "$2" "$3"; fi
}

campo() { node -e 'const j=JSON.parse(require("fs").readFileSync(0,"utf8")); const v=j[process.argv[1]]; console.log(Array.isArray(v) ? v.join(",") : v)' "$1" <<<"$CUERPO"; }

# Texto del último correo recibido por un destinatario en Mailpit.
ultimo_correo() {
    local id
    id=$(curl -s "$MAILPIT/api/v1/search?query=to:$1&limit=1" | node -e 'const j=JSON.parse(require("fs").readFileSync(0,"utf8")); console.log(j.messages.length ? j.messages[0].ID : "")')
    [ -z "$id" ] && return 0
    curl -s "$MAILPIT/api/v1/message/$id" | node -e 'const j=JSON.parse(require("fs").readFileSync(0,"utf8")); console.log(j.Subject + "\n" + j.Text)'
}
cantidad_correos() { curl -s "$MAILPIT/api/v1/search?query=to:$1" | node -e 'console.log(JSON.parse(require("fs").readFileSync(0,"utf8")).messages_count)'; }
codigo_de() { ultimo_correo "$1" | grep -oE '\b[0-9]{6}\b' | head -n1; }
enlace_de() { ultimo_correo "$1" | grep -oE 'https?://[^ <>"]+/restablecer/[0-9a-f]{64}' | head -n1; }
# Simula el paso del tiempo: corre los tokens del alumno 16 minutos al pasado (respeta el CHECK de 15 minutos).
vencer_tokens() { sql "UPDATE token_un_solo_uso SET fecha_emision = fecha_emision - INTERVAL '16 minutes', fecha_vencimiento = fecha_vencimiento - INTERVAL '16 minutes' WHERE legajo_alumno = $1;"; }

titulo "Preparación: base con schema.sql + seed.sql y Mailpit vacío"
"${PSQL[@]}" < db/schema.sql && "${PSQL[@]}" < db/seed.sql && echo "   base recargada"
curl -s -X DELETE "$MAILPIT/api/v1/messages" >/dev/null && echo "   Mailpit vacío"

# =====================================================================================
titulo "CU01 Registrarse (alumno pendiente: 23150 Domínguez, Tomás)"

paso "Alt. 4: formato inválido (legajo 0, DNI de 3 dígitos, correo de otro dominio) y campos vacíos"
llamar 400 POST /acceso/registro '{"legajo":0,"dni":"123","correoInstitucional":"tomas@gmail.com"}'
debe_decir "Ingresá un número entero de 1 a 99999."; debe_decir "Ingresá 8 dígitos, sin puntos."; debe_decir "@frsf.utn.edu.ar"
llamar 400 POST /acceso/registro '{}'
debe_decir "Este campo es obligatorio."
llamar 400 POST /acceso/registro '{"legajo":"abc","dni":"43870112","correoInstitucional":"tdominguez@frsf.utn.edu.ar"}'

paso "Alt. 5: legajo y DNI no corresponden a un alumno activo (inexistente, DNI de otro, alumno inactivo)"
llamar 404 POST /acceso/registro '{"legajo":99999,"dni":"43870112","correoInstitucional":"tdominguez@frsf.utn.edu.ar"}'
debe_decir "No se encontró un alumno activo con los datos ingresados"
llamar 404 POST /acceso/registro '{"legajo":23150,"dni":"44123456","correoInstitucional":"tdominguez@frsf.utn.edu.ar"}'
llamar 404 POST /acceso/registro '{"legajo":21877,"dni":"42566310","correoInstitucional":"nquiroga@frsf.utn.edu.ar"}'

paso "Alt. 6: el alumno ya tiene la cuenta activa (24817 Herrera)"
llamar 409 POST /acceso/registro '{"legajo":24817,"dni":"44123456","correoInstitucional":"cherrera@frsf.utn.edu.ar"}'
debe_decir "Ya tenés una cuenta activa. Iniciá sesión con tu legajo y contraseña"

paso "Alt. 7: el correo no coincide con el registrado"
llamar 422 POST /acceso/registro '{"legajo":23150,"dni":"43870112","correoInstitucional":"otro.correo@frsf.utn.edu.ar"}'
debe_decir "El correo ingresado no coincide con el registrado para el alumno"
verificar "correos enviados hasta ahora" "$(cantidad_correos tdominguez@frsf.utn.edu.ar)" 0

paso "Flujo de excepción: Servicio de correo no disponible (se detiene Mailpit)"
docker stop utn-opina-mailpit >/dev/null
llamar 503 POST /acceso/registro '{"legajo":23150,"dni":"43870112","correoInstitucional":"tdominguez@frsf.utn.edu.ar"}'
debe_decir "No fue posible enviar el correo. Intentá nuevamente más tarde"
verificar "tokens guardados (la transacción se deshizo)" "$(sql 'SELECT count(*) FROM token_un_solo_uso')" 0
docker start utn-opina-mailpit >/dev/null
for _ in $(seq 1 20); do curl -s -o /dev/null "$MAILPIT/api/v1/messages" && break; sleep 0.5; done

paso "Pasos 3 a 9: datos correctos (el legajo admite ceros a la izquierda: \"023150\") → se envía el código"
llamar 204 POST /acceso/registro '{"legajo":"023150","dni":"43870112","correoInstitucional":"TDominguez@frsf.utn.edu.ar"}'
CODIGO1=$(codigo_de tdominguez@frsf.utn.edu.ar)
verificar "código recibido en Mailpit (6 dígitos)" "$(grep -cE '^[0-9]{6}$' <<<"$CODIGO1")" 1
echo "   correo: $(ultimo_correo tdominguez@frsf.utn.edu.ar | head -n1) · código $CODIGO1"

paso "Alt. 4 del código: formato inválido y vacío"
llamar 400 POST /acceso/registro/23150/verificacion 'codigo=12a45' "" form
debe_decir "Ingresá los 6 dígitos del código."
llamar 400 POST /acceso/registro/23150/verificacion
debe_decir "Este campo es obligatorio."

paso "Alt. 12: código incorrecto"
INCORRECTO=$(printf '%06d' $(( (10#$CODIGO1 + 1) % 1000000 )))
llamar 422 POST /acceso/registro/23150/verificacion "codigo=$INCORRECTO" "" form
debe_decir "El código ingresado es incorrecto"

paso "Alt. 11: código vencido (se simulan 16 minutos) → informa y envía uno nuevo"
vencer_tokens 23150
llamar 422 POST /acceso/registro/23150/verificacion "codigo=$CODIGO1" "" form
debe_decir "El código se encuentra vencido. Te enviaremos uno nuevo"
CODIGO2=$(codigo_de tdominguez@frsf.utn.edu.ar)
verificar "correos recibidos (se envió un código nuevo)" "$(cantidad_correos tdominguez@frsf.utn.edu.ar)" 2
verificar "el código nuevo es distinto" "$([ "$CODIGO2" != "$CODIGO1" ] && echo si)" si
llamar 422 POST /acceso/registro/23150/verificacion "codigo=$CODIGO1" "" form
debe_decir "El código ingresado es incorrecto"

paso "Decisión 7: definir la contraseña sin haber verificado el código → se trata como vencido y se reenvía"
llamar 422 POST /acceso/registro/23150/contrasena '{"nuevaContrasena":"Tomas2026","confirmacion":"Tomas2026"}'
debe_decir "El código se encuentra vencido. Te enviaremos uno nuevo"
CODIGO3=$(codigo_de tdominguez@frsf.utn.edu.ar)
verificar "estado de la cuenta" "$(sql 'SELECT estado_cuenta FROM alumno WHERE legajo = 23150')" PENDIENTE_ACTIVACION
llamar 422 POST /acceso/registro/23150/verificacion "codigo=$CODIGO2" "" form
debe_decir "El código ingresado es incorrecto"

paso "Pasos 10 a 12: código correcto; es de un solo uso"
llamar 204 POST /acceso/registro/23150/verificacion "codigo=$CODIGO3" "" form
llamar 422 POST /acceso/registro/23150/verificacion "codigo=$CODIGO3" "" form
debe_decir "El código ingresado es incorrecto"

paso "Alt. 15: contraseña sin el formato de RF02 o confirmación distinta"
llamar 400 POST /acceso/registro/23150/contrasena '{"nuevaContrasena":"abc","confirmacion":"abc"}'
debe_decir "Debe tener entre 8 y 64 caracteres."; debe_decir "Debe contener al menos una letra mayúscula."; debe_decir "Debe contener al menos un número."
llamar 400 POST /acceso/registro/23150/contrasena '{"nuevaContrasena":"Tomas 2026","confirmacion":"Tomas 2026"}'
debe_decir "No debe contener espacios."
llamar 400 POST /acceso/registro/23150/contrasena '{"nuevaContrasena":"TOMAS2026","confirmacion":"TOMAS2026"}'
debe_decir "Debe contener al menos una letra minúscula."
llamar 400 POST /acceso/registro/23150/contrasena '{"nuevaContrasena":"Tomas2026","confirmacion":"Tomas2027"}'
debe_decir "Las contraseñas no coinciden."
llamar 400 POST /acceso/registro/23150/contrasena "{\"nuevaContrasena\":\"Aa1$(printf 'x%.0s' $(seq 1 62))\",\"confirmacion\":\"x\"}"
debe_decir "Debe tener entre 8 y 64 caracteres."

paso "Pasos 15 a 17: contraseña válida → la cuenta queda activa con la contraseña hasheada"
llamar 204 POST /acceso/registro/23150/contrasena '{"nuevaContrasena":"Tomás2026!","confirmacion":"Tomás2026!"}'
verificar "estado de la cuenta" "$(sql 'SELECT estado_cuenta FROM alumno WHERE legajo = 23150')" ACTIVA
verificar "hash BCrypt costo 12 (nunca texto plano)" "$(sql 'SELECT left(contrasena_hash, 7) FROM alumno WHERE legajo = 23150')" '$2a$12$'
llamar 409 POST /acceso/registro '{"legajo":23150,"dni":"43870112","correoInstitucional":"tdominguez@frsf.utn.edu.ar"}'
llamar 200 POST /acceso/ingreso '{"legajo":23150,"contrasena":"Tomás2026!"}'

# =====================================================================================
titulo "CU02 Iniciar sesión como alumno"

paso "Alt. 4: formato inválido"
llamar 400 POST /acceso/ingreso '{"legajo":100000,"contrasena":""}'
debe_decir "Ingresá un número entero de 1 a 99999."; debe_decir "Este campo es obligatorio."
llamar 400 POST /acceso/ingreso "{\"legajo\":24817,\"contrasena\":\"$(printf 'a%.0s' $(seq 1 65))\"}"
debe_decir "Máximo 64 caracteres."

paso "Alt. 5: credenciales incorrectas (contraseña errónea, legajo inexistente, cuenta pendiente)"
llamar 401 POST /acceso/ingreso '{"legajo":24817,"contrasena":"Otra2026"}'
debe_decir "El legajo o la contraseña son incorrectos"
llamar 401 POST /acceso/ingreso '{"legajo":99999,"contrasena":"Camila2026"}'
llamar 401 POST /acceso/ingreso '{"legajo":25003,"contrasena":"Lucia2026"}'

paso "Alt. 6: alumno inactivo con la contraseña correcta (21877 Quiroga)"
llamar 403 POST /acceso/ingreso '{"legajo":21877,"contrasena":"Nicolas2026"}'
debe_decir "No estás habilitado para ingresar al sistema. Comunicate con la administración"

paso "Pasos 5 a 7: ingreso correcto (legajo con cero a la izquierda) → menú principal (RF03)"
llamar 200 POST /acceso/ingreso '{"legajo":"024817","contrasena":"Camila2026"}'
TOKEN_CAMILA=$(campo token)
verificar "menú" "$(campo opcionesMenu)" "Opiniones,Cargar opinión,Mis opiniones,Usuario"
verificar "nombre para mostrar" "$(campo nombreUsuario)" "Camila Herrera"

# =====================================================================================
titulo "CU05 Consultar perfil"

paso "Sin sesión, con token inválido y con sesión de alumno"
llamar 401 GET /perfil
debe_decir "Iniciá sesión para continuar."
llamar 401 GET /perfil "" "token-inventado"
debe_decir "Tu sesión expiró por inactividad. Iniciá sesión nuevamente."
llamar 200 GET /perfil "" "$TOKEN_CAMILA"
verificar "carreras (orden alfabético)" "$(campo carreras)" "Ingeniería en Sistemas de Información,Ingeniería Industrial"

paso "Decisión 28: una carrera inactiva se muestra con «(Inactiva)»"
sql "UPDATE carrera SET estado = 'INACTIVO' WHERE nombre = 'Ingeniería Industrial'"
llamar 200 GET /perfil "" "$TOKEN_CAMILA"
verificar "carreras" "$(campo carreras)" "Ingeniería en Sistemas de Información,Ingeniería Industrial (Inactiva)"
sql "UPDATE carrera SET estado = 'ACTIVO' WHERE nombre = 'Ingeniería Industrial'"

# =====================================================================================
titulo "CU06 Modificar contraseña (Camila)"

paso "Alt. 4: campos vacíos, formato de RF02 y confirmación distinta"
llamar 400 PUT /perfil/contrasena '{"contrasenaActual":"","nuevaContrasena":"","confirmacion":""}' "$TOKEN_CAMILA"
debe_decir '"contrasenaActual":"Este campo es obligatorio."'; debe_decir '"nuevaContrasena":"Este campo es obligatorio."'
llamar 400 PUT /perfil/contrasena '{"contrasenaActual":"Camila2026","nuevaContrasena":"camila","confirmacion":"camilo"}' "$TOKEN_CAMILA"
debe_decir "Debe contener al menos una letra mayúscula."; debe_decir "Las contraseñas no coinciden."

paso "Alt. 5: contraseña actual incorrecta"
llamar 422 PUT /perfil/contrasena '{"contrasenaActual":"Incorrecta1","nuevaContrasena":"Camila2027","confirmacion":"Camila2027"}' "$TOKEN_CAMILA"
debe_decir "La contraseña actual es incorrecta"

paso "Pasos 6 y 7: contraseña modificada → la anterior deja de servir"
llamar 204 PUT /perfil/contrasena '{"contrasenaActual":"Camila2026","nuevaContrasena":"Camila2027","confirmacion":"Camila2027"}' "$TOKEN_CAMILA"
llamar 401 POST /acceso/ingreso '{"legajo":24817,"contrasena":"Camila2026"}'
llamar 200 POST /acceso/ingreso '{"legajo":24817,"contrasena":"Camila2027"}'

# =====================================================================================
titulo "CU04 Cerrar sesión"

llamar 204 POST /acceso/cierre "" "$TOKEN_CAMILA"
llamar 401 GET /perfil "" "$TOKEN_CAMILA"
debe_decir "Tu sesión expiró por inactividad. Iniciá sesión nuevamente."
llamar 204 POST /acceso/cierre "" "$TOKEN_CAMILA"

# =====================================================================================
titulo "CU03 Restablecer contraseña (Federico Luna, 22964)"

paso "Alt. 4: formato inválido"
llamar 400 POST /acceso/restablecimiento 'correo=fluna@gmail.com' "" form
debe_decir "@frsf.utn.edu.ar"
llamar 400 POST /acceso/restablecimiento
debe_decir "Este campo es obligatorio."

paso "Alt. 5: el correo no es de un alumno activo con cuenta activa (inexistente, pendiente, inactivo)"
llamar 422 POST /acceso/restablecimiento 'correo=nadie@frsf.utn.edu.ar' "" form
debe_decir "No existe una cuenta activa asociada al correo ingresado"
llamar 422 POST /acceso/restablecimiento 'correo=libarra@frsf.utn.edu.ar' "" form
llamar 422 POST /acceso/restablecimiento 'correo=nquiroga@frsf.utn.edu.ar' "" form

paso "Flujo de excepción: Servicio de correo no disponible"
docker stop utn-opina-mailpit >/dev/null
llamar 503 POST /acceso/restablecimiento 'correo=fluna@frsf.utn.edu.ar' "" form
debe_decir "No fue posible enviar el correo. Intentá nuevamente más tarde"
docker start utn-opina-mailpit >/dev/null
for _ in $(seq 1 20); do curl -s -o /dev/null "$MAILPIT/api/v1/messages" && break; sleep 0.5; done

paso "Pasos 5 a 7: se envía el enlace"
llamar 204 POST /acceso/restablecimiento 'correo=fluna@frsf.utn.edu.ar' "" form
ENLACE1=$(enlace_de fluna@frsf.utn.edu.ar); TOKEN1=${ENLACE1##*/}
echo "   enlace recibido: $ENLACE1"

paso "Alt. 9: enlace inexistente; enlace reemplazado por uno nuevo; enlace vencido"
llamar 404 GET "/acceso/restablecimiento/$(printf '0%.0s' $(seq 1 64))"
debe_decir "El enlace de recuperación no es válido o se encuentra vencido"
llamar 204 POST /acceso/restablecimiento 'correo=fluna@frsf.utn.edu.ar' "" form
ENLACE2=$(enlace_de fluna@frsf.utn.edu.ar); TOKEN2=${ENLACE2##*/}
llamar 404 GET "/acceso/restablecimiento/$TOKEN1"
llamar 204 GET "/acceso/restablecimiento/$TOKEN2"
vencer_tokens 22964
llamar 404 GET "/acceso/restablecimiento/$TOKEN2"
llamar 404 POST "/acceso/restablecimiento/$TOKEN2" '{"nuevaContrasena":"Federico2027","confirmacion":"Federico2027"}'
debe_decir "El enlace de recuperación no es válido o se encuentra vencido"

paso "Pasos 8 a 10 con un enlace vigente; alt. 12: formato inválido"
llamar 204 POST /acceso/restablecimiento 'correo=FLuna@frsf.utn.edu.ar' "" form
TOKEN3=$(enlace_de fluna@frsf.utn.edu.ar); TOKEN3=${TOKEN3##*/}
llamar 204 GET "/acceso/restablecimiento/$TOKEN3"
llamar 400 POST "/acceso/restablecimiento/$TOKEN3" '{"nuevaContrasena":"federico","confirmacion":"federico"}'
debe_decir "Debe contener al menos una letra mayúscula."
llamar 400 POST "/acceso/restablecimiento/$TOKEN3" '{"nuevaContrasena":"Federico2027","confirmacion":"Federico2028"}'
debe_decir "Las contraseñas no coinciden."

paso "Pasos 13 y 14: contraseña restablecida; el enlace es de un solo uso"
llamar 204 POST "/acceso/restablecimiento/$TOKEN3" '{"nuevaContrasena":"Federico2027","confirmacion":"Federico2027"}'
llamar 404 GET "/acceso/restablecimiento/$TOKEN3"
llamar 404 POST "/acceso/restablecimiento/$TOKEN3" '{"nuevaContrasena":"Federico2028","confirmacion":"Federico2028"}'
llamar 401 POST /acceso/ingreso '{"legajo":22964,"contrasena":"Federico2026"}'
llamar 200 POST /acceso/ingreso '{"legajo":22964,"contrasena":"Federico2027"}'
TOKEN_FEDERICO=$(campo token)

# =====================================================================================
titulo "CU13 Iniciar sesión como administrador (admin.opina)"

paso "Alt. 4: formato inválido"
llamar 400 POST /admin/acceso/ingreso "{\"usuario\":\"$(printf 'u%.0s' $(seq 1 51))\",\"contrasena\":\"\"}"
debe_decir "Máximo 50 caracteres."; debe_decir "Este campo es obligatorio."

paso "Alt. 5: credenciales incorrectas"
llamar 401 POST /admin/acceso/ingreso '{"usuario":"admin.opina","contrasena":"Otra2026"}'
debe_decir "El usuario o la contraseña son incorrectos"
llamar 401 POST /admin/acceso/ingreso '{"usuario":"otro.admin","contrasena":"Inicial2026"}'

paso "Alt. 6: primer ingreso → la sesión solo permite cambiar la contraseña inicial"
llamar 200 POST /admin/acceso/ingreso '{"usuario":"admin.opina","contrasena":"Inicial2026"}'
TOKEN_ADMIN=$(campo token)
verificar "primerIngreso" "$(campo primerIngreso)" true
llamar 403 GET /admin/alumnos "" "$TOKEN_ADMIN"
debe_decir "Por seguridad, debés cambiar la contraseña inicial"

paso "Alt. 6.3: la contraseña nueva no cumple RF02 o no coincide"
llamar 400 PUT /admin/acceso/contrasena-inicial '{"nuevaContrasena":"admin","confirmacion":"admin"}' "$TOKEN_ADMIN"
debe_decir "Debe tener entre 8 y 64 caracteres."
llamar 400 PUT /admin/acceso/contrasena-inicial '{"nuevaContrasena":"Admin2026","confirmacion":"Admin2027"}' "$TOKEN_ADMIN"
debe_decir "Las contraseñas no coinciden."

paso "Alt. 6.4 y 6.5: contraseña registrada → la misma sesión ya accede al panel"
llamar 204 PUT /admin/acceso/contrasena-inicial '{"nuevaContrasena":"Admin2026","confirmacion":"Admin2026"}' "$TOKEN_ADMIN"
verificar "primer_ingreso en la base" "$(sql "SELECT primer_ingreso FROM administrador WHERE nombre_usuario = 'admin.opina'")" f
llamar 404 GET /admin/alumnos "" "$TOKEN_ADMIN"
echo "   (404: pasó el filtro de sesión; el endpoint de CU14 se implementa en la etapa 6)"
llamar 409 PUT /admin/acceso/contrasena-inicial '{"nuevaContrasena":"Admin2027","confirmacion":"Admin2027"}' "$TOKEN_ADMIN"
debe_decir "La contraseña inicial ya fue cambiada."

paso "Pasos 5 a 7 en un ingreso posterior: sin cambio obligatorio y con el panel de administración"
llamar 401 POST /admin/acceso/ingreso '{"usuario":"admin.opina","contrasena":"Inicial2026"}'
llamar 200 POST /admin/acceso/ingreso '{"usuario":"admin.opina","contrasena":"Admin2026"}'
verificar "primerIngreso" "$(campo primerIngreso)" false
verificar "panel" "$(campo opcionesMenu)" "Alumnos,Carreras,Materias,Docentes,Asociaciones carrera-materia,Materias en curso,Asignaciones docentes,Importar datos"
TOKEN_ADMIN2=$(campo token)

paso "FiltroSesion: cada rol solo accede a sus rutas; CU04 también cierra la sesión del administrador"
llamar 403 GET /perfil "" "$TOKEN_ADMIN2"
debe_decir "No tenés permiso para acceder a esta sección."
llamar 403 GET /admin/alumnos "" "$TOKEN_FEDERICO"
llamar 204 POST /acceso/cierre "" "$TOKEN_ADMIN2"
llamar 401 GET /admin/alumnos "" "$TOKEN_ADMIN2"

# =====================================================================================
titulo "Resultado"
echo "   verificaciones correctas: $OK"
echo "   fallas:                   $FALLAS"
[ "$FALLAS" -eq 0 ]
