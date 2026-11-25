#!/usr/bin/env bash
# Görev 3 düzeltme 2: cqlsh, Cassandra'nın cqlshlib modülünü bulamıyor (sistem Python 3.14 klasöründe duruyor).
# Sadece cqlshlib'i gösteren ayrı bir yol hazırlar ve /usr/local/bin/cqlsh sarmalayıcısına ekler.
set -euo pipefail
SCHEMA="$(cd "$(dirname "$0")/.." && pwd)/BIG_DATA_P3/scripts/cassandra-schema.cql"

INIT="$(dpkg -L cassandra 2>/dev/null | grep 'cqlshlib/__init__.py$' | head -1 || true)"
[ -n "$INIT" ] || INIT="$(find /usr -path '*cqlshlib/__init__.py' 2>/dev/null | head -1 || true)"
if [ -z "$INIT" ]; then echo "cqlshlib bulunamadı"; dpkg -L cassandra | grep -i cqlsh; exit 1; fi
LIBDIR="$(dirname "$INIT")"
echo ">> cqlshlib: $LIBDIR"
mkdir -p "$HOME/.cqlsh-lib"
ln -sfn "$LIBDIR" "$HOME/.cqlsh-lib/cqlshlib"

PY="$(grep -oE 'exec "[^"]+"' /usr/local/bin/cqlsh | head -1 | cut -d'"' -f2)"
echo ">> cqlsh Python: $PY"
sudo tee /usr/local/bin/cqlsh >/dev/null <<WRAP
#!/usr/bin/env bash
export PYTHONPATH="$HOME/.cqlsh-lib\${PYTHONPATH:+:\$PYTHONPATH}"
exec "$PY" /usr/bin/cqlsh.py "\$@"
WRAP
sudo chmod +x /usr/local/bin/cqlsh
cat /usr/local/bin/cqlsh

cqlsh -e "SELECT release_version FROM system.local"
cqlsh -f "$SCHEMA"
cqlsh -e "DESCRIBE TABLE pos.expenses"
cqlsh -e "SELECT count(*) FROM pos.expenses"
