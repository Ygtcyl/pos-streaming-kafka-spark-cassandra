#!/usr/bin/env bash
# Proje 3 — Görev 3: Cassandra 5.0 (apt) + 1G heap + pos.expenses şeması
set -euo pipefail
SCHEMA="$(cd "$(dirname "$0")/.." && pwd)/BIG_DATA_P3/scripts/cassandra-schema.cql"

if ! command -v cassandra >/dev/null 2>&1; then
  sudo mkdir -p /etc/apt/keyrings
  curl -fsSL https://downloads.apache.org/cassandra/KEYS | sudo tee /etc/apt/keyrings/apache-cassandra.asc >/dev/null
  echo "deb [signed-by=/etc/apt/keyrings/apache-cassandra.asc] https://debian.cassandra.apache.org 50x main" \
    | sudo tee /etc/apt/sources.list.d/cassandra.sources.list
  sudo apt-get update
  sudo apt-get install -y cassandra
fi

ENV=/etc/cassandra/cassandra-env.sh
sudo sed -i -E 's|^#?MAX_HEAP_SIZE=.*|MAX_HEAP_SIZE="1G"|; s|^#?HEAP_NEWSIZE=.*|HEAP_NEWSIZE="200M"|' "$ENV"
echo ">> Bellek ayarı:"; grep -nE '^(MAX_HEAP_SIZE|HEAP_NEWSIZE)=' "$ENV"

sudo systemctl enable cassandra >/dev/null 2>&1 || true
sudo systemctl restart cassandra
echo ">> Cassandra açılıyor (1-2 dk sürebilir)..."
for i in $(seq 1 36); do
  if cqlsh -e "SELECT release_version FROM system.local" >/dev/null 2>&1; then break; fi
  sleep 5
done
cqlsh -e "SELECT release_version FROM system.local"
nodetool status
cqlsh -f "$SCHEMA"
cqlsh -e "DESCRIBE TABLE pos.expenses"
