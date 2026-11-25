# SWE 307 — Proje 3: Kafka → Spark → Cassandra Veri Yolu

Hazırlayan: **Yiğit Çaylı**

POS simülatörü saniyede bir harcama üretir → Kafka (departman topic'leri) → Spark akış işi → Cassandra `pos.expenses`.
Web uygulaması (Spring Boot 4.1) kişi bilgisini **Postgres**'ten, fotoğrafı **HDFS**'ten, toplam harcamayı **Spark** ile Cassandra'dan alır.

| Parça | Sürüm | Nerede |
|---|---|---|
| Kafka + ZooKeeper | 3.9.1 | systemd (`zookeeper`, `kafka`) |
| Cassandra | 5.0.9 | systemd (`cassandra`), keyspace `pos` |
| Spark | 3.5.3 (Scala 2.12) | `/usr/local/spark`, akış: `scripts/stream.scala` |
| HDFS | 3.x | `/usr/local/hadoop`, fotoğraflar `/images` |
| PostgreSQL | 18 | Windows servisi, veritabanı `swe307_project3` |
| Web | Spring Boot 4.1, Java 17 | `./gradlew bootRun` → http://localhost:8080 |

## Gösterim sırası

```bash
cd /mnt/c/Users/HP/Desktop/swe307_mert/BIG_DATA_P3
bash scripts/start-all-p3.sh                       # HDFS, ZooKeeper, Kafka, Cassandra + durum özeti
# T1: cd ../POSserver && mvn -q compile exec:java  # POS: saniyede bir kayıt
# T2: bash scripts/run-stream.sh                   # Spark: Kafka -> Cassandra ("batch N: X rows")
# T3: ./gradlew bootRun                            # Web
# Tarayıcı: http://localhost:8080/  → "scott" ara → toplam harcama, sayfa yenilendikçe artar
bash scripts/stop-all-p3.sh                        # bitince (önce T1-T3'te Ctrl+C)
```

Canlı kontrol: `cqlsh -e "SELECT count(*) FROM pos.expenses"` · Kafka: `kafka-console-consumer.sh --topic RESEARCH --bootstrap-server localhost:9092`

## Bir kez yapılan kurulum

- Topic'ler: `bash scripts/createTopics.sh`
- Cassandra şeması: `cqlsh -f scripts/cassandra-schema.cql`
- Postgres verisi: `bash ../setup/05-db.sh` (database/schema.sql + data.sql)
- Fotoğraflar: `bash scripts/load-images.sh` (hocanın images.zip'i → HDFS /images)

## Notlar

- Hocanın POS'unda departman rastgele seçiliyordu; kopyamızda (`../POSserver`) kişinin gerçek departman topic'ine yazılır. Sayfadaki departman her durumda Postgres'ten gelir.
- Hocanın `pro3.scala` örneğinde `subscribe` 4 kez çağrılıp yalnız sonuncusu (ACCOUNTING) okunuyordu; `stream.scala` dört topic'i tek listede okur, bozuk satırları atlar, checkpoint ile yeniden başlatmada tekrar yazmaz.
- Spark 3.5 ile Spring Boot 4 aynı JVM'de: Jackson 2.15.2'ye, antlr4-runtime 4.9.3'e sabitlendi; bu yüzden veritabanı erişimi JPA yerine `JdbcClient` ile.
- Docker kullanılmadı.
