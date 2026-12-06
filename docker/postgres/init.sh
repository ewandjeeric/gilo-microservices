#!/bin/sh
# Une base et un utilisateur par micro-service (même instance PostgreSQL au lancement).
set -e
for svc in utilisateurs logements facturation notifications; do
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<SQL
CREATE USER gilo_$svc WITH PASSWORD '${SERVICES_DB_PASSWORD:-gilo}';
CREATE DATABASE gilo_$svc OWNER gilo_$svc;
REVOKE ALL ON DATABASE gilo_$svc FROM PUBLIC;
SQL
done
