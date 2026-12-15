#!/usr/bin/env bash
# =====================================================================================
# Funciones comunes de las pruebas de punta a punta (se incluye con "source").
# Cada llamada indica el código HTTP esperado; al final, "resultado" informa el total.
# =====================================================================================
set -u
cd "$(dirname "${BASH_SOURCE[0]}")/.."

API=${API:-http://localhost:8080/api}
PSQL=(docker exec -i utn-opina-db psql -U utn_opina -d utn_opina -q -t -A -v ON_ERROR_STOP=1)
OK=0
FALLAS=0
CODIGO=""
CUERPO=""

titulo() { printf '\n=== %s ===\n' "$*"; }
paso() { printf '\n-- %s\n' "$*"; }
sql() { "${PSQL[@]}" -c "$1"; }

recargar_base() { "${PSQL[@]}" < db/schema.sql && "${PSQL[@]}" < db/seed.sql && echo "   base recargada"; }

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

# Abre una sesión de alumno y devuelve el token.
token_alumno() {
    printf '{"legajo":%s,"contrasena":"%s"}' "$1" "$2" | curl -s -H 'Content-Type: application/json' --data-binary @- "$API/acceso/ingreso" \
        | node -e 'console.log(JSON.parse(require("fs").readFileSync(0,"utf8")).token)'
}

resultado() {
    titulo "Resultado"
    echo "   verificaciones correctas: $OK"
    echo "   fallas:                   $FALLAS"
    [ "$FALLAS" -eq 0 ]
}
