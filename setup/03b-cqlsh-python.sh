#!/usr/bin/env bash
# Görev 3 düzeltme: cqlsh Python 3.6–3.13 istiyor, sistemde 3.14 var.
# Sistemin python3'üne dokunmadan cqlsh için uygun bir Python bulur/kurar ve /usr/local/bin/cqlsh sarmalayıcısı yazar.
set -euo pipefail
SCHEMA="$(cd "$(dirname "$0")/.." && pwd)/BIG_DATA_P3/scripts/cassandra-schema.cql"

CQLPY=""
for c in /usr/bin/cqlsh.py /usr/share/cassandra/bin/cqlsh.py; do [ -f "$c" ] && CQLPY="$c" && break; done
if [ -z "$CQLPY" ]; then echo "cqlsh.py bulunamadı:"; ls -l "$(command -v cqlsh)"; dpkg -L cassandra | grep cqlsh; exit 1; fi

PY=""
for v in 3.13 3.12 3.11 3.10 3.9; do
  for cand in "/usr/bin/python$v" "/usr/local/bin/python$v"; do
    if [ -x "$cand" ]; then PY="$cand"; break 2; fi
  done
done
if [ -z "$PY" ]; then
  for v in 3.13 3.12 3.11; do
    if apt-cache show "python$v" >/dev/null 2>&1; then sudo apt-get install -y "python$v" && PY="/usr/bin/python$v" && break; fi
  done
fi
if [ -z "$PY" ]; then
  echo ">> apt'de uygun Python yok, uv ile bağımsız Python 3.12 kuruluyor (sistem python3'ü değişmez)"
  export PATH="$HOME/.local/bin:$PATH"
  command -v uv >/dev/null 2>&1 || curl -LsSf https://astral.sh/uv/install.sh | sh
  uv python install 3.12
  PY="$(uv python find 3.12)"
fi
echo ">> cqlsh için Python: $PY ($("$PY" --version))"

sudo tee /usr/local/bin/cqlsh >/dev/null <<WRAP
#!/usr/bin/env bash
exec "$PY" "$CQLPY" "\$@"
WRAP
sudo chmod +x /usr/local/bin/cqlsh
hash -r

nodetool status
for i in $(seq 1 24); do
  /usr/local/bin/cqlsh -e "SELECT release_version FROM system.local" >/dev/null 2>&1 && break
  sleep 5
done
/usr/local/bin/cqlsh -e "SELECT release_version FROM system.local"
/usr/local/bin/cqlsh -f "$SCHEMA"
/usr/local/bin/cqlsh -e "DESCRIBE TABLE pos.expenses"
