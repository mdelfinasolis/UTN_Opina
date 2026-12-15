#!/usr/bin/env bash
# =====================================================================================
# RNF05: la sesión se cierra tras N minutos de inactividad (30 en producción).
# Para no esperar media hora, levantar la API con SESION_MINUTOS_INACTIVIDAD=1:
#   SESION_MINUTOS_INACTIVIDAD=1 ./mvnw spring-boot:run      (en api/)
#   API=http://localhost:8080/api bash pruebas/etapa3_inactividad.sh
# Requiere el seed cargado (usa 22964 Luna, Federico; si corrió etapa3_acceso.sh, su contraseña es Federico2027).
# =====================================================================================
set -u
API=${API:-http://localhost:8080/api}
CONTRASENA=${CONTRASENA:-Federico2027}

hora() { date +%H:%M:%S; }
perfil() { curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$API/perfil"; }

TOKEN=$(printf '{"legajo":22964,"contrasena":"%s"}' "$CONTRASENA" | curl -s -H 'Content-Type: application/json' --data-binary @- "$API/acceso/ingreso" \
    | node -e 'console.log(JSON.parse(require("fs").readFileSync(0,"utf8")).token)')
echo "$(hora)  ingreso: sesión abierta"
sleep 40
echo "$(hora)  +40 s  GET /perfil -> $(perfil)   (esperado 200; registra actividad)"
sleep 40
echo "$(hora)  +80 s  GET /perfil -> $(perfil)   (esperado 200: pasó más de 1 minuto desde el ingreso, pero solo 40 s desde el último pedido)"
sleep 65
echo "$(hora) +145 s  65 s sin actividad:"
curl -s -w '  -> HTTP %{http_code}\n' -H "Authorization: Bearer $TOKEN" "$API/perfil"
