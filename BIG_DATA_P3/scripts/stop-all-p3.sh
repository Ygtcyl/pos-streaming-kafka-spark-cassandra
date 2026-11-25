#!/usr/bin/env bash
# Proje 3 servislerini durdurur (POS, akış işi ve bootRun'ı önce Ctrl+C ile kapat).
set -uo pipefail
. "$(cd "$(dirname "$0")" && pwd)/hdfs-lib.sh"
sudo systemctl stop kafka
sudo systemctl stop zookeeper
sudo systemctl stop cassandra
as_hdfs "$HADOOP_DIR/sbin/stop-dfs.sh"
sudo jps
