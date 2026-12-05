#!/usr/bin/env bash
# Görev 5/Adım 1: psql istemcisi + swe307_project3 veritabanı + emp/dept verisi (Postgres Windows'ta)
set -euo pipefail
D="$(cd "$(dirname "$0")/../BIG_DATA_P3/database" && pwd)"
command -v psql >/dev/null 2>&1 || { sudo apt-get update && sudo apt-get install -y postgresql-client; }
export PGPASSWORD="${PGPASSWORD:-postgres}"  # export PGPASSWORD beforehand to use your own password
psql -h localhost -U postgres -d postgres -tc "SELECT 1 FROM pg_database WHERE datname='swe307_project3'" | grep -q 1 \
  || psql -h localhost -U postgres -d postgres -c "CREATE DATABASE swe307_project3"
psql -h localhost -U postgres -d swe307_project3 -v ON_ERROR_STOP=1 -q -f "$D/schema.sql" -f "$D/data.sql"
psql -h localhost -U postgres -d swe307_project3 -c "select count(*), count(mgr), count(comm) from emp"
