#!/usr/bin/env bash
# Proje 3 servislerini başlatır: HDFS, ZooKeeper, Kafka, Cassandra (+ Postgres kontrolü, Windows'ta).
set -uo pipefail
P3="$(cd "$(dirname "$0")/.." && pwd)"
. "$P3/scripts/hdfs-lib.sh"
ok()   { echo "  [OK]   $*"; }
bad()  { echo "  [HATA] $*"; }

echo ">> SSH (start-dfs.sh localhost'a ssh ile bağlanır)"
sudo systemctl start ssh 2>/dev/null || sudo service ssh start 2>/dev/null || true
echo ">> HDFS (kullanıcı: $HDFS_USER)"
hdfs_up || as_hdfs "$HADOOP_DIR/sbin/start-dfs.sh"
for i in $(seq 1 30); do hdfs_up && break; sleep 2; done
echo ">> ZooKeeper + Kafka + Cassandra"
sudo systemctl start zookeeper kafka cassandra

echo ">> Cassandra'nın açılması bekleniyor..."
for i in $(seq 1 36); do cqlsh -e "SELECT now() FROM system.local" >/dev/null 2>&1 && break; sleep 5; done

echo ">> Durum"
port_open 9000 && ok "HDFS NameNode (:9000)" || bad "HDFS NameNode (:9000)"
port_open 9866 && ok "HDFS DataNode (:9866)" || bad "HDFS DataNode (:9866)"
systemctl is-active --quiet zookeeper && ok "ZooKeeper" || bad "ZooKeeper"
systemctl is-active --quiet kafka && ok "Kafka" || bad "Kafka"
cqlsh -e "SELECT now() FROM system.local" >/dev/null 2>&1 && ok "Cassandra" || bad "Cassandra"
timeout 2 bash -c '</dev/tcp/localhost/5432' 2>/dev/null && ok "Postgres (Windows, :5432)" || bad "Postgres :5432 (Windows'ta servisi başlat)"
/usr/local/kafka/bin/kafka-topics.sh --list --bootstrap-server localhost:9092 2>/dev/null | grep -E 'ACCOUNTING|RESEARCH|SALES|OPERATIONS' | tr '\n' ' '; echo

cat <<MSG

>> Şimdi 3 ayrı terminalde:
   T1 POS      : cd $P3/../POSserver && mvn -q compile exec:java
   T2 Akış     : bash $P3/scripts/run-stream.sh
   T3 Web      : cd $P3 && ./gradlew bootRun
   Tarayıcı    : http://localhost:8080/
MSG
