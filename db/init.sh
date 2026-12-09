#!/usr/bin/env bash
# Crea la base capital_humano, el esquema y los datos de prueba.
# Uso: ./db/init.sh            (usa el usuario "postgres" en localhost)
#      PGUSER=miusuario PGHOST=localhost ./db/init.sh
set -euo pipefail
cd "$(dirname "$0")"
DB=${DB_NAME:-capital_humano}
export PGUSER=${PGUSER:-postgres}
export PGHOST=${PGHOST:-localhost}

psql -d postgres -v ON_ERROR_STOP=1 -c "DROP DATABASE IF EXISTS ${DB};" -c "CREATE DATABASE ${DB};"
psql -d "${DB}" -v ON_ERROR_STOP=1 -f esquema_capital.sql
psql -d "${DB}" -v ON_ERROR_STOP=1 -f datos_prueba.sql
echo "Base '${DB}' lista (esquema + datos de prueba)."
