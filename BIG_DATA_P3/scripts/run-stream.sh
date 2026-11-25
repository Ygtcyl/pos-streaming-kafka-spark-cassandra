#!/usr/bin/env bash
# Kafka -> Spark -> Cassandra akış işini başlatır (Ctrl+C ile durur)
DIR="$(cd "$(dirname "$0")" && pwd)"
SPARK_SHELL="${SPARK_HOME:-/usr/local/spark}/bin/spark-shell"
exec "$SPARK_SHELL" --master 'local[2]' --driver-memory 1g \
  --packages org.apache.spark:spark-sql-kafka-0-10_2.12:3.5.3,com.datastax.spark:spark-cassandra-connector_2.12:3.5.1 \
  --conf spark.cassandra.connection.host=127.0.0.1 \
  --conf spark.sql.shuffle.partitions=2 \
  -i "$DIR/stream.scala"
