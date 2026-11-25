# SWE 307 Proje 3 — Kafka → Spark → Cassandra Veri Yolu: Tasarım

Tarih: 24.11.2026 · Teslim: 26.11.2026 Perşembe, derste canlı gösterim

## 1. Amaç ve neden

Ödev (pro3-26.pdf): Bir POS simülatörü saniyede bir kredi kartı harcaması üretir. Kayıt Kafka'ya, kişinin departman topic'ine düşer. Spark her kaydı anında Cassandra'ya yazar. Tarayıcıdan bir çalışan sorulduğunda Spark, Cassandra'dan o kişinin harcamalarını okur, toplamı hesaplar ve controller'a verir. Sayfa şunları gösterir:
`<fotoğraf, ename, yönetici adı, maaş, komisyon, departman, toplam harcama>`

Neden: ders projesi. Başarı ölçütü, perşembe günü derste uçtan uca canlı çalışan bir sistem göstermek:
- POS çalışırken Cassandra'ya kayıt akıyor.
- Sayfa yenilendikçe toplam harcama artıyor.

Süre yaklaşık 1,5 gün olduğu için her karar "en az riskle çalışır hale getirmek" yönünde verildi.

## 2. Hedefler, kapsam dışı, kaçınılacaklar

**Hedefler**
- Kafka (4 topic), Spark ve Cassandra tek düğüm olarak WSL Ubuntu'ya kurulur. HDFS zaten kurulu.
- Kafka → Spark → Cassandra akışı sürekli çalışır.
- Spring Boot uygulaması:
  - çalışan ve departman bilgisini Postgres'ten,
  - fotoğrafı HDFS'ten,
  - toplam harcamayı Spark'tan (Cassandra üzerinden) alır.
- Çalışan sayfası ödevdeki 7 alanı gösterir. Ek olarak kişinin son 10 harcamasını listeler.

**Kapsam dışı**
- Redis ve Ollama. Proje 2'den çıkarılır.
- Fotoğraf yükleme arayüzü. Fotoğraflar komut satırından bir kez HDFS'e yüklenir.
- Kullanıcı girişi, React arayüzü, çok düğümlü kurulum.
- Kişi bazında olmayan raporlar.

**Kaçınılacaklar (çalışsa bile başarısızlık sayılır)**
- **Docker veya başka bir container kullanmak** (-15 puan). Her şey doğrudan WSL'e kurulur.
- **Departmanı Kafka topic'inden almak.** Hocanın POS'u topic'i rastgele seçiyor (§4.1). Sayfadaki departman her zaman Postgres'ten gelir.
- **Toplamı Java'da veya SQL'de hesaplamak.** Ödev hesabın Spark'ta yapılmasını istiyor.
- **Spark ile Spring Boot arasındaki bağımlılık çakışmasında saatlerce kaybolmak.** Bu adım zaman sınırlıdır ve bir geri dönüş planı vardır (§6.3).

## 3. Kısıtlar

- Ortam: Windows üzerinde **WSL Ubuntu**. Proje klasörü: `C:\Users\HP\Desktop\swe307_mert`.
- Veritabanı: **PostgreSQL kalıyor.** Ödev MySQL diyor, ama hoca Postgres'e izin verdi.
- Proje 2 temeli (`BIG_DATA_P2`): Spring Boot 4.1.1, Java 17, Gradle, Thymeleaf. HDFS istemcisi `hadoop-client:3.4.1`, HDFS adresi `hdfs://localhost:9000`.
- Hocanın kullandığı sürümler (w9 notları):
  - Spark 3.5.3, Scala 2.12
  - `spark-sql-kafka-0-10_2.12:3.5.3`
  - ZooKeeper ile çalışan Kafka (systemctl üzerinden)
- **Spark–Cassandra bağlayıcısının son resmi sürümü 3.5.1 ve sadece Spark 3.5'i destekliyor.** Bu yüzden Spark 3.5.x'e sabitlenir, Spark 4 kullanılmaz.
- Cassandra **5.0.x**, çünkü Java 17'yi resmi olarak destekleyen ilk sürüm (4.1 sadece Java 8 ve 11'i destekliyor).
- Veri dosyaları:
  - `emp.csv`, `dept.csv`: ödev PDF'inde ve `spark/` klasöründe.
  - Çalışan fotoğrafları: hocanın GitHub deposunda (`ozmen54/SWE307-2026`).

## 4. Mevcut parçalar

### 4.1 POS simülatörü (`w9/POSserver`, hocanın kodu)
- Saniyede bir **doğrudan Kafka'ya** yazar (`127.0.0.1:9092`). Bu yüzden bizim producer yazmamıza gerek yok.
- Kayıt biçimi virgül ve boşlukla ayrılır:
  `7788, 2025-12-10T11:23:26.647738045, Cinema, Entertainment, 2, 80.00`
  Alanlar: `user_id, date_time, description, type, count, payment`. Tarih nanosaniye hassasiyetinde.
- Topic adları büyük harfle: `ACCOUNTING(10), RESEARCH(20), SALES(30), OPERATIONS(40)`.
- **Hata:** Departman kişiden bağımsız, rastgele seçiliyor (`(r.nextInt(4)+1)*10`).
  - **Karar:** Kendi kopyamızda bu satırı sabit bir empno → deptno eşlemesiyle düzeltiyoruz (14 çalışan, `emp.csv`'den).
  - Kodumuz yine de topic'e güvenmez. Hoca kendi POS'unu çalıştırsa bile sistem doğru çalışır.
  - OPERATIONS (40) departmanında çalışan yok, bu topic düzeltilmiş POS ile boş kalır. Bu bekleniyor.
- Maven ile çalıştırılır: `mvn exec:java`.

### 4.2 Hocanın Spark örnekleri
- `w9/pro3.scala` ve `pro3-1.scala`: Kafka'dan okuyup Cassandra'ya yazan şablon (dbusteed/spark-structured-streaming'den uyarlanmış).
- **Hata:** `.option("subscribe", …)` dört kez ayrı ayrı çağrılıyor, son çağrı öncekileri eziyor ve sadece ACCOUNTING okunuyor. Doğrusu tek bir seçenekle virgüllü liste vermek: `"ACCOUNTING,RESEARCH,SALES,OPERATIONS"`.
- `sparkJavaConsoleApp`: Hocanın Java uygulaması içinde Spark çalıştırma örneği (`SparkSession`, `local[*]`). Toplam hesabı bu modele göre yapılacak.

### 4.3 Proje 2'den kalacaklar
- `HdfsConfig`, `HdfsService`, `ImageController` (`/images/{fileName}`, HDFS'ten okur). Olduğu gibi kalır.
- `nginx/nginx.conf`.
- Diğer her şey (öğrenci, yer, rezervasyon, chat, Ollama, Redis) çıkarılır.

## 5. Yaklaşımlar

Asıl soru: Spark nerede çalışacak?

| | Yaklaşım | Avantaj | Dezavantaj |
|---|---|---|---|
| **A — seçilen** | Akış işi ayrı çalışır (`spark-shell` betiği). Toplam hesabı Spring Boot'un içindeki `SparkSession` ile yapılır. | Hocanın gösterdiği model. Ödevdeki "Spark hesaplar, controller'a verir" maddesine doğrudan uyar. | Spark 3.5 ile Spring Boot aynı JVM'de çalışır. Jackson, servlet, log4j ve Hadoop sürümleri çakışabilir. |
| B | Tek bir Spark uygulaması hem akışı yönetir hem küçük bir HTTP ucuyla toplamları verir. Spring Boot bu uca HTTP ile sorar. | Bağımlılık çakışması olmaz. | Hocanın modelinden sapar, iki süreç arasında HTTP katmanı gerekir. |
| C | Spring Boot'u 3.x'e düşürüp A'yı uygulamak | — | Çakışmalar aynen duruyor, üstelik Proje 2 kodu bozulur. Sadece A'nın geri dönüş planı olarak tutulur (§6.3). |

**Seçim: A.** Kullanıcı hocanın modeliyle ilerlemeyi seçti. B önerilmişti, reddedildi.

## 6. Tasarım

### 6.1 Genel akış

```
POSserver (düzeltilmiş kopya) ──► Kafka: ACCOUNTING | RESEARCH | SALES | OPERATIONS
                                        │
                     stream.scala (spark-shell, sürekli çalışır)
                                        ▼
                               Cassandra: pos.expenses
                                        ▲  (sorgu anında okur)
Tarayıcı ─► nginx:80 ─► Spring Boot:8080 ─┼─ SparkSession (local[*]) → toplam, son 10 harcama
                                          ├─ Postgres: emp, dept
                                          └─ HDFS: /images/<img>
```

### 6.2 Cassandra şeması (benim kararım)

```sql
CREATE KEYSPACE IF NOT EXISTS pos
  WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};

CREATE TABLE IF NOT EXISTS pos.expenses (
  empno       int,
  date_time   timestamp,
  description text,
  type        text,
  count       int,
  payment     decimal,
  topic       text,
  PRIMARY KEY ((empno), date_time)
) WITH CLUSTERING ORDER BY (date_time DESC);
```

- **Partition key `empno`:** "bu kişinin harcamaları" sorgusu, bağlayıcının filtreyi Cassandra'ya iletmesi (predicate pushdown) sayesinde tek partition okur.
- **`date_time DESC`:** son 10 harcamayı ucuza getirir.
- **`payment decimal`:** toplam kuruşu kuruşuna doğru çıkar (float yuvarlama hatası olmaz).
- **`topic`:** sadece kayıt amaçlı tutulur, sayfada kullanılmaz.

### 6.3 Spark akış işi: `spark/stream.scala`

Kaynak: hocanın `pro3.scala` dosyası, düzeltilmiş hali.

1. `readStream.format("kafka")`
   - `kafka.bootstrap.servers=localhost:9092`
   - `subscribe=ACCOUNTING,RESEARCH,SALES,OPERATIONS`
   - `startingOffsets=earliest`
2. `CAST(value AS STRING)` ve `topic` seçilir. Satır `,` ile bölünür, her alan `trim` edilir. Tipler: `int`, `timestamp`, `string`, `string`, `int`, `decimal(10,2)`.
3. `writeStream.foreachBatch` ile her mini batch `pos.expenses`'e `append` modunda yazılır.
   - Tetikleyici varsayılan bırakılır, yani her kayıt hemen işlenir ("immediately").
   - `checkpointLocation` kalıcı bir klasöre verilir. Böylece yeniden başlatınca aynı kayıtlar tekrar yazılmaz.
   - Yine de tekrar yazılsa sorun olmaz: aynı `(empno, date_time)` aynı satırın üzerine yazılır.
4. Bozuk satırlar (parse edilemeyen) atlanır, iş durmaz.
5. Çalıştırma komutu:
   ```
   spark-shell --packages org.apache.spark:spark-sql-kafka-0-10_2.12:3.5.3,com.datastax.spark:spark-cassandra-connector_2.12:3.5.1 \
     --conf spark.cassandra.connection.host=127.0.0.1 -i stream.scala
   ```

### 6.4 Spring Boot uygulaması: `BIG_DATA_P3`

Proje 2 yeni bir klasöre (`swe307_mert/BIG_DATA_P3`) kopyalanır. Gereksiz parçalar silinir.

**Veri (Postgres, yeni veritabanı `swe307_project3`)**
- `dept(deptno PK, dname, loc)`
- `emp(empno PK, ename, job, mgr NULL, hiredate date, sal numeric, comm numeric NULL, deptno FK, img)`
- Yükleme `database/schema.sql` ve `data.sql` ile, `emp.csv` ve `dept.csv`'den yapılır:
  - KING'in yönetici alanı `\000` → `NULL`
  - Boş komisyon → `NULL`
  - `17-DEC-1980` biçimindeki tarihler → `date`

**Spark içeride**
- `SparkConfig`, bir `SparkSession` bean'i oluşturur:
  - `master=local[*]`
  - `spark.cassandra.connection.host=127.0.0.1`
  - `spark.ui.enabled=false`
  - uygulama kapanırken `stop()` çağrılır.
- Bağımlılıklar:
  - `spark-core_2.12:3.5.3`
  - `spark-sql_2.12:3.5.3`
  - `spark-cassandra-connector_2.12:3.5.1`
- **Bilinen çakışmalar ve beklenen çözümleri** (ilk iş olarak bir smoke test ile doğrulanır):
  - **Jackson 2:** Spark'ın Scala modülü 2.15.x istiyor. Jackson 2 sürümü 2.15.x'e sabitlenir. Spring Boot 4 kendisi Jackson 3 kullandığı için etkilenmemeli.
  - **Servlet:** Spark `javax.servlet` bekliyor, Spring Boot `jakarta` kullanıyor. Gerekirse `javax.servlet:javax.servlet-api:4.0.1` eklenir.
  - **Log4j:** `log4j-slf4j2-impl` hariç tutulur (Spring Boot'un logback'iyle döngü oluşturuyor).
  - **Java 17:** Spark'ın gerektirdiği `--add-opens` JVM ayarları `bootRun` çalıştırma ayarlarına eklenir.
  - **Hadoop:** Spark'ın getirdiği `hadoop-client-api/runtime 3.3.4` ile projedeki `hadoop-client 3.4.1` çakışırsa tek sürüme indirilir.
- **Zaman sınırı:** Smoke test (Spring Boot açılır ve `pos.expenses`'ten `count()` döner) yaklaşık 2 saatte geçmezse:
  1. önce Spring Boot 3.5.x'e inilir,
  2. o da olmazsa yaklaşım B'ye geçilir.

**Servisler**
- `ExpenseService` (Spark):
  - `totalFor(empno)`: `spark.read.format("org.apache.spark.sql.cassandra")` ile `keyspace=pos, table=expenses` okunur, `filter(empno = ?)`, ardından `agg(sum(payment))`. Kayıt yoksa 0 döner.
  - `recentFor(empno, 10)`: aynı filtre, `orderBy(date_time desc)`, `limit 10`.
- `EmpService`: Postgres'ten çalışan bilgisini getirir. Yönetici adı için `mgr` üzerinden kendi tablosuyla birleştirme (self-join), departman adı için `dept` ile birleştirme yapar.

**Sayfalar (Thymeleaf)**
- `GET /`: 14 çalışanın listesi (Postgres'ten) ve isimle arama kutusu.
  - Arama büyük/küçük harfe duyarsızdır: `scott` yazınca SCOTT bulunur.
  - Sonuç varsa `/emp/{empno}` adresine yönlendirir, yoksa "bulunamadı" mesajı gösterir.
- `GET /emp/{empno}`: fotoğraf (`/images/{img}`, HDFS), ename, yönetici adı (KING için boş), maaş, komisyon (yoksa "–"), departman adı, toplam harcama (2 basamak), son 10 harcama tablosu.

**Fotoğraflar:** Hocanın GitHub deposundaki `*.jpg` dosyaları `hdfs dfs -put` ile `/images` altına bir kez yüklenir. `emp.img` sütunundaki dosya adları bunlarla eşleşir.

### 6.5 Kurulum ve çalıştırma sırası

Kullanıcı kurulumları teker teker, birlikte yapmak istiyor. Her adım bir öncekini doğrulayarak ilerler.

1. **Kafka + ZooKeeper** (hocanın yolu: Kafka 3.x, ZooKeeper modu).
   - 4 topic oluşturulur (`w9/createTopics.sh`).
   - POS çalıştırılır, `kafka-console-consumer` ile kayıtların aktığı görülür.
2. **Cassandra 5.0.** Heap küçük tutulur (WSL'in RAM'i sınırlı). `cqlsh` ile şema (§6.2) kurulur.
3. **Spark 3.5.3.** Hadoop zaten kurulu. `stream.scala` çalıştırılır, `cqlsh`'te satırların arttığı görülür.
4. **Postgres verisi + HDFS fotoğrafları.**
5. **Spring Boot:** önce Spark smoke testi, sonra servisler ve sayfalar.
6. **Uçtan uca prova:** her şeyi sıfırdan başlatma ve durdurma betikleri (`start-all-p3.sh` / `stop-all-p3.sh`).

WSL notu: Hocanın komutları `systemctl` kullanıyor. Bu, WSL'de systemd açık değilse çalışmaz (`/etc/wsl.conf` → `[boot] systemd=true`). Açık değilse servisler kendi `bin/` betikleriyle başlatılır.

## 7. Kullanıcının verdiği kararlar

- Postgres kalacak, Redis ve Ollama çıkarılacak, konu emp/dept olacak.
- Ortam WSL.
- Hocanın modeliyle ilerlenecek (yaklaşım A).
- Sayfa tasarımı (liste + arama + çalışan detayı + son harcamalar) onaylandı.

## 8. Benim kararlarım (onaylandı, kontrol edilebilir)

- Spark 3.5.3, Scala 2.12, bağlayıcı 3.5.1. Cassandra 5.0.
- Spring Boot 4.1'de kalmak; geri dönüş planı 3.5 → B.
- Akış işini Scala betiği olarak `spark-shell -i` ile çalıştırmak (sbt yok).
- POS kopyasında departmanı düzeltmek, departmanı hiçbir zaman topic'ten okumamak.
- Cassandra şeması (§6.2), `decimal` tipinde ödeme.
- Yeni proje klasörü `BIG_DATA_P3`, yeni Postgres veritabanı `swe307_project3`.

## 9. Uygulayıcıya bırakılanlar

- Paket ve sınıf adları, HTML/CSS görünümü.
- Gradle'daki tam dışlama (exclude) listesi ve JVM bayrakları. Smoke test sırasında belirlenir.
- Checkpoint klasörünün yeri, başlatma betiklerinin içeriği.
- Kafka'nın tam 3.x sürümü (ZooKeeper destekleyen son 3.x tercih edilir).
- Git deposu kurulumu (yeni repo mu, Proje 2 fork'u mu): kullanıcıya sorulur, kod tarafını etkilemez.
