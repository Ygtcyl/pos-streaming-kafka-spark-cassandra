#!/usr/bin/env bash
# Hocanın deposundaki images.zip'i indirir ve çalışan fotoğraflarını HDFS /images altına yükler.
set -euo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
TMP="$(mktemp -d)"
. "$DIR/hdfs-lib.sh"
HDFS="$HADOOP_DIR/bin/hdfs"
chmod 755 "$TMP"   # HDFS kullanıcısı ($HDFS_USER) dosyaları okuyabilsin

hdfs_up || { echo ">> HDFS kapalı, başlatılıyor ($HDFS_USER)"; as_hdfs "$HADOOP_DIR/sbin/start-dfs.sh"; sleep 10; }

echo ">> images.zip indiriliyor"
curl -fL -o "$TMP/images.zip" https://github.com/ozmen54/SWE307-2026/raw/main/images.zip
python3 -m zipfile -e "$TMP/images.zip" "$TMP/x"
chmod -R a+rX "$TMP"

as_hdfs "$HDFS dfs -mkdir -p /images"
find "$TMP/x" -type f \( -iname '*.jpg' -o -iname '*.jpeg' -o -iname '*.png' \) -print0 \
  | xargs -0 -I{} sudo -u "$HDFS_USER" -H env "${HDFS_ENV[@]}" "$HDFS" dfs -put -f {} /images/
echo ">> HDFS /images:"
$HDFS dfs -ls /images | awk 'NR>1{print "   " $NF}'

echo ">> Postgres'teki img adlarıyla karşılaştırma (eksik olanlar):"
missing=0
for f in $(grep -oE "'[a-z]+\.jpg'" "$DIR/../database/data.sql" | tr -d "'"); do
  $HDFS dfs -test -e "/images/$f" || { echo "   EKSİK: $f"; missing=1; }
done
[ $missing -eq 0 ] && echo "   hepsi tamam (14/14)"
rm -rf "$TMP"
