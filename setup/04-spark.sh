#!/usr/bin/env bash
# Proje 3 — Görev 4/Adım 1: Spark 3.5.3 (Hadoop3, Scala 2.12) kurulumu
set -euo pipefail
VER=3.5.3
PKG="spark-$VER-bin-hadoop3.tgz"
ARCHIVE="https://archive.apache.org/dist/spark/spark-$VER"
 
# Hızlı aynalar önce; archive.apache.org bağlantı başına hız sınırlı, en sona.
MIRRORS=(
  "https://dlcdn.apache.org/spark/spark-$VER"
  "https://repo.huaweicloud.com/apache/spark/spark-$VER"
  "https://mirrors.aliyun.com/apache/spark/spark-$VER"
)
 
verify() {  # SHA-512 ile doğrula; .sha512 alınamazsa en azından arşivin sağlam açıldığını kontrol et
  local want got
  want=$(curl -fsSL --max-time 60 "$ARCHIVE/$PKG.sha512" 2>/dev/null \
         | tr -d ' \n' | grep -oE '[0-9a-fA-F]{128}' | head -1 | tr 'A-F' 'a-f' || true)
  if [ -n "$want" ]; then
    got=$(sha512sum "$1" | cut -d' ' -f1)
    [ "$got" = "$want" ]
  else
    echo "  (sha512 alınamadı, tar bütünlük testi yapılıyor)"
    tar -tzf "$1" >/dev/null
  fi
}
 
download() {
  cd /tmp
  rm -f "$PKG.part"
  for m in "${MIRRORS[@]}"; do
    echo ">> Deneniyor: $m"
    # 30 sn boyunca 300 KB/s altında kalırsa bu aynayı bırak, sıradakine geç
    if curl -fL --connect-timeout 10 --speed-limit 300000 --speed-time 30 \
            -o "$PKG.part" "$m/$PKG" && verify "$PKG.part"; then
      mv "$PKG.part" "$PKG"; return 0
    fi
    rm -f "$PKG.part"
  done
 
  echo ">> Aynalar olmadı, archive.apache.org'dan indiriliyor"
  if command -v aria2c >/dev/null; then
    # Çoklu bağlantı: bağlantı başına hız sınırını aşmanın yolu
    aria2c -x 16 -s 16 -k 1M --file-allocation=none -d /tmp -o "$PKG.part" "$ARCHIVE/$PKG"
  else
    echo "   (ipucu: 'sudo apt install -y aria2' ile çok daha hızlı iner)"
    wget -c --show-progress -O "$PKG.part" "$ARCHIVE/$PKG"
  fi
  verify "$PKG.part" || { echo "!! İndirilen dosya bozuk"; rm -f "$PKG.part"; exit 1; }
  mv "$PKG.part" "$PKG"
}
 
if [ ! -x /usr/local/spark/bin/spark-shell ]; then
  # Var olan dosya yarım kalmış olabilir: doğrulanmıyorsa silip yeniden indir
  if [ -f "/tmp/$PKG" ] && ! verify "/tmp/$PKG"; then
    echo ">> /tmp/$PKG bozuk/yarım, siliniyor"; rm -f "/tmp/$PKG"
  fi
  [ -f "/tmp/$PKG" ] || download
  sudo tar -xzf "/tmp/$PKG" -C /usr/local
  sudo rm -rf /usr/local/spark
  sudo mv "/usr/local/spark-$VER-bin-hadoop3" /usr/local/spark
fi
sudo chown -R "$USER:$USER" /usr/local/spark
grep -q SPARK_HOME ~/.bashrc || echo 'export SPARK_HOME=/usr/local/spark; export PATH=$PATH:$SPARK_HOME/bin:$SPARK_HOME/sbin' >> ~/.bashrc
/usr/local/spark/bin/spark-submit --version 2>&1 | grep -E "version|Scala"
 