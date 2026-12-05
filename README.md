# POS Expense Streaming Pipeline — Kafka → Spark → Cassandra

A real-time data pipeline. A point-of-sale (POS) simulator produces one expense record per second, Kafka carries it, a Spark Structured Streaming job writes it into Cassandra, and a Spring Boot web app shows each employee's live spending total next to their profile and photo.

```
POS simulator ──▶ Kafka (one topic per department) ──▶ Spark Structured Streaming ──▶ Cassandra  pos.expenses
                                                                                          │
PostgreSQL (emp / dept) ──┐                                                               │
HDFS (/images photos) ────┼──▶ Spring Boot web app ◀── Spark (in-app) total & recent ─────┘
```

## What it does

- **POSserver/**: Java producer that writes each expense to the Kafka topic of the employee's real department (`ACCOUNTING`, `RESEARCH`, `SALES`, `OPERATIONS`)
- **BIG_DATA_P3/scripts/stream.scala**: Spark job that reads all four topics in one subscription, skips malformed messages and uses checkpointing so a restart does not write duplicates
- **BIG_DATA_P3/**: Spring Boot 4 web app. Employee data comes from PostgreSQL (`JdbcClient`), photos from HDFS, and the employee's total and recent expenses are computed with Spark over Cassandra.
- **setup/**: install and configuration scripts for Kafka, Cassandra, Spark and the PostgreSQL sample data (WSL / Ubuntu)

## Tech Stack

Java 17 · Spring Boot 4.1 · Apache Kafka 3.9 · Apache Spark 3.5 (Scala) · Apache Cassandra 5 · Hadoop HDFS · PostgreSQL · Gradle / Maven · JUnit

## Engineering notes

- Spark 3.5 and Spring Boot 4 share one JVM. Spark's SQL parser needs ANTLR 4.9 and Hibernate needs 4.13, so the app uses `JdbcClient` instead of JPA, with `antlr4-runtime` pinned to 4.9.3 and Jackson pinned to 2.15.2.
- POS timestamps have nanosecond precision. They are truncated to microseconds before conversion because Spark timestamps are microsecond-based.
- Kafka and ZooKeeper data directories are moved out of `/tmp` so topics survive WSL restarts.

## Running

Step-by-step setup and demo instructions (in Turkish) are in [BIG_DATA_P3/README.md](BIG_DATA_P3/README.md). Database credentials come from `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` (default user and password: `postgres`).

Developed for SWE 307 (Big Data) at Sakarya University.
