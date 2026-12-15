#!/usr/bin/env bash
# Genera un certificado TLS autofirmado en deploy/certs para probar el despliegue en una máquina local.
# En producción se reemplaza por el certificado de la facultad (fullchain.pem y privkey.pem).
# Uso: bash deploy/generar-certificado.sh [nombre-del-servidor]
set -euo pipefail
cd "$(dirname "$0")"
nombre="${1:-localhost}"
mkdir -p certs
MSYS_NO_PATHCONV=1 openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout certs/privkey.pem -out certs/fullchain.pem \
  -subj "/CN=${nombre}" -addext "subjectAltName=DNS:${nombre}"
echo "Certificado autofirmado para ${nombre} en deploy/certs/"
