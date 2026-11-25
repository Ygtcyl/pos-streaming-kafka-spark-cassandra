#!/usr/bin/env bash
# Proje 3 — Görev 1: Kafka 3.9.1 + ZooKeeper (systemd) + 4 topic
set -euo pipefail
KAFKA_VER=3.9.1
KAFKA_DIR=/usr/local/kafka
DATA_DIR="$HOME/kafka-data"
JAVA_HOME_DIR="$(dirname "$(dirname "$(readlink -f "$(which java)")")")"
echo ">> JAVA_HOME = $JAVA_HOME_DIR"

if [ ! -d "$KAFKA_DIR" ]; then
  cd /tmp
  [ -f "kafka_2.13-${KAFKA_VER}.tgz" ] || wget -q --show-progress "https://archive.apache.org/dist/kafka/${KAFKA_VER}/kafka_2.13-${KAFKA_VER}.tgz"
  sudo tar -xzf "kafka_2.13-${KAFKA_VER}.tgz" -C /usr/local
  sudo mv "/usr/local/kafka_2.13-${KAFKA_VER}" "$KAFKA_DIR"
fi
sudo chown -R "$USER:$USER" "$KAFKA_DIR"
mkdir -p "$DATA_DIR/zookeeper" "$DATA_DIR/kafka-logs"
sed -i "s|^dataDir=.*|dataDir=$DATA_DIR/zookeeper|" "$KAFKA_DIR/config/zookeeper.properties"
sed -i "s|^log.dirs=.*|log.dirs=$DATA_DIR/kafka-logs|" "$KAFKA_DIR/config/server.properties"
grep -q KAFKA_HOME ~/.bashrc || echo 'export KAFKA_HOME=/usr/local/kafka; export PATH=$PATH:$KAFKA_HOME/bin' >> ~/.bashrc

sudo tee /etc/systemd/system/zookeeper.service >/dev/null <<UNIT
[Unit]
Description=Apache ZooKeeper (Kafka)
After=network.target
[Service]
Type=simple
User=$USER
Environment="JAVA_HOME=$JAVA_HOME_DIR"
Environment="KAFKA_HEAP_OPTS=-Xmx512m -Xms512m"
ExecStart=$KAFKA_DIR/bin/zookeeper-server-start.sh $KAFKA_DIR/config/zookeeper.properties
ExecStop=$KAFKA_DIR/bin/zookeeper-server-stop.sh
Restart=on-abnormal
[Install]
WantedBy=multi-user.target
UNIT

sudo tee /etc/systemd/system/kafka.service >/dev/null <<UNIT
[Unit]
Description=Apache Kafka
Requires=zookeeper.service
After=zookeeper.service
[Service]
Type=simple
User=$USER
Environment="JAVA_HOME=$JAVA_HOME_DIR"
Environment="KAFKA_HEAP_OPTS=-Xmx512m -Xms512m"
ExecStart=$KAFKA_DIR/bin/kafka-server-start.sh $KAFKA_DIR/config/server.properties
ExecStop=$KAFKA_DIR/bin/kafka-server-stop.sh
Restart=on-abnormal
[Install]
WantedBy=multi-user.target
UNIT

sudo systemctl daemon-reload
sudo systemctl enable --now zookeeper
sleep 5
sudo systemctl enable --now kafka

echo ">> Kafka'nın açılması bekleniyor..."
for i in $(seq 1 30); do
  "$KAFKA_DIR/bin/kafka-topics.sh" --bootstrap-server localhost:9092 --list >/dev/null 2>&1 && break
  sleep 2
done
for t in ACCOUNTING RESEARCH SALES OPERATIONS; do
  "$KAFKA_DIR/bin/kafka-topics.sh" --create --if-not-exists --topic "$t" \
    --bootstrap-server localhost:9092 --replication-factor 1 --partitions 1
done
echo ">> Topic listesi:"
"$KAFKA_DIR/bin/kafka-topics.sh" --list --bootstrap-server localhost:9092
systemctl is-active zookeeper kafka
