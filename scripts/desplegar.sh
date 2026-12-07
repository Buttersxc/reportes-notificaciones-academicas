#!/bin/sh
# Actualiza el sistema en el servidor a una versión publicada en GHCR. Lo ejecuta GitHub Actions por SSH en cada push
# a main (job "desplegar"), y también sirve a mano, por ejemplo para volver a una versión anterior:
#
#   sh desplegar.sh sha-<commit completo> [dueño-en-GHCR]
#
# Debe estar junto a docker-compose.prod.yml y al .env del servidor. Guarda la versión en IMAGE_TAG (y el dueño en
# GHCR_OWNER) dentro del .env, para que un "docker compose up" posterior use las mismas imágenes. Si los servicios
# no quedan sanos (healthy), vuelve a la versión que estaba antes y termina con error.
set -eu

cd "$(dirname "$0")"
VERSION="${1:?Uso: sh desplegar.sh <etiqueta de la imagen> [dueño en GHCR]}"
DUENO="${2:-}"
COMPOSE="docker compose -f docker-compose.prod.yml"
ESPERA="${ESPERA_SEGUNDOS:-600}"

if [ ! -f .env ]; then
    echo "Falta el archivo .env junto a docker-compose.prod.yml (cópialo de .env.prod.example y completa las claves)." >&2
    exit 1
fi

# Cambia (o agrega) VARIABLE=valor en el .env sin tocar las demás líneas.
fijar() {
    if grep -q "^$1=" .env; then
        sed -i "s|^$1=.*|$1=$2|" .env
    else
        printf '%s=%s\n' "$1" "$2" >> .env
    fi
}

# Versión en ejecución antes de este despliegue (vacía la primera vez).
ANTERIOR="$(grep '^IMAGE_TAG=' .env | tail -n 1 | cut -d= -f2-)"

fijar IMAGE_TAG "$VERSION"
if [ -n "$DUENO" ]; then
    fijar GHCR_OWNER "$DUENO"
fi

echo "Desplegando la versión $VERSION (antes: ${ANTERIOR:-ninguna})"
if $COMPOSE pull && $COMPOSE up -d --remove-orphans --wait --wait-timeout "$ESPERA"; then
    $COMPOSE ps
    echo "Versión $VERSION en servicio."
    exit 0
fi

echo "La versión $VERSION no quedó sana:" >&2
$COMPOSE ps >&2 || true
if [ -n "$ANTERIOR" ] && [ "$ANTERIOR" != "$VERSION" ]; then
    echo "Volviendo a la versión $ANTERIOR" >&2
    fijar IMAGE_TAG "$ANTERIOR"
    $COMPOSE up -d --remove-orphans --wait --wait-timeout "$ESPERA" || true
fi
exit 1
