# Proje 3 — Kafka → Spark → Cassandra Veri Yolu: Uygulama Planı

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Hedef:** POS → Kafka → Spark → Cassandra akışını kurmak. Spring Boot sayfasında bir çalışanın bilgisi (Postgres), fotoğrafı (HDFS) ve Spark'ın hesapladığı toplam harcaması gösterilecek.

**Mimari:**
- Hocanın POS'u (departman hatası düzeltilmiş kopyası) Kafka'ya yazar.
- `spark-shell -i stream.scala` her kaydı `pos.expenses` tablosuna yazar.
- Spring Boot 4.1, kendi içindeki `SparkSession` (`local[*]`) ile Cassandra'dan okuyup toplamı hesaplar.
- Her şey WSL içinde çalışır. Tarayıcı Windows'tan `localhost` ile bağlanır.

**Teknolojiler:**
- Kafka 3.9.1 (ZooKeeper modunda), Cassandra 5.0.x, Spark 3.5.3 (Scala 2.12)
- `spark-sql-kafka-0-10_2.12:3.5.3`, `spark-cassandra-connector_2.12:3.5.1`
- Spring Boot 4.1.1, Java 17, Gradle, Thymeleaf, PostgreSQL, Hadoop HDFS 3.4

**Tasarım belgesi:** `docs/superpowers/specs/2026-11-24-pro3-data-path-design.md`

**Çalışma şekli:** Kurulum ve çalıştırma komutlarını kullanıcı kendi WSL terminalinde çalıştırır ve çıktıyı sohbete yapıştırır. Kod dosyalarını ajan, kullanıcının klasörüne (`C:\Users\HP\Desktop\swe307_mert` = WSL'de `/mnt/c/Users/HP/Desktop/swe307_mert`, aşağıda `$P`) yazar. Testleri ve derlemeyi kullanıcı WSL'de çalıştırır.

## Genel Kısıtlar

- Docker veya başka bir container yok (-15 puan).
- Spark 3.5.x'te sabit kalınır, Spark 4 kullanılmaz. Bağlayıcı `spark-cassandra-connector_2.12:3.5.1`.
- Topic adları: `ACCOUNTING`, `RESEARCH`, `SALES`, `OPERATIONS`. Departman eşlemesi: 10, 20, 30, 40.
- Sayfadaki departman **her zaman Postgres'ten** gelir, Kafka topic'inden asla alınmaz.
- Toplam **Spark'ta** hesaplanır: `sum(payment)`.
- Postgres veritabanı `swe307_project3`, kullanıcı `postgres` / `123456` (Proje 2 ile aynı).
- HDFS adresi `hdfs://localhost:9000`, fotoğraflar `/images` altında.
- Redis ve Ollama projeden tamamen çıkarılır.
- Bellek sınırları:
  - Cassandra `MAX_HEAP_SIZE=1G`, `HEAP_NEWSIZE=200M`
  - Kafka ve ZooKeeper `KAFKA_HEAP_OPTS="-Xmx512m -Xms512m"`
  - `spark-shell --driver-memory 1g`
  - Spring Boot `-Xmx1g`
- Spark smoke testi için zaman sınırı yaklaşık 2 saat. Aşılırsa Spring Boot 3.5.x'e inilir. Yaklaşım B'ye geçmeden önce kullanıcıya sorulur.

## İnceleme Odağı

1. **Henüz hiç harcaması olmayan çalışan** (yeni Cassandra tablosu): toplam `0.00` gösterilir, hata ya da boşluk çıkmaz. → Görev 7 ve 9
2. **KING (yöneticisi yok) ve komisyonu boş çalışanlar:** yönetici alanı boş, komisyon "–" gösterilir. Sayfa 500 hatası vermez. → Görev 8 ve 9
3. **Küçük harf veya boşluklu arama** (`" scott "`): SCOTT bulunur. Olmayan isimde "bulunamadı" mesajı çıkar. → Görev 8 ve 9
4. **Bozuk Kafka mesajı** (örneğin console producer'dan elle yazılmış `merhaba`): akış işi çökmez, sonraki geçerli kayıtlar yazılmaya devam eder. → Görev 4
5. **Akış işinin yeniden başlatılması:** checkpoint sayesinde kaldığı yerden devam eder, tabloda satır sayısı katlanmaz. → Görev 4

---

### Görev 0: Ortam kontrolü (kullanıcı çalıştırır)

**Dosyalar:** yok.

- [ ] **Adım 1: Durumu kontrol et**

```bash
free -h; nproc; java -version; mvn -v; which psql hdfs spark-shell; ls /usr/local
ps -p 1 -o comm=      # "systemd" ise systemctl kullanılabilir
cat /etc/wsl.conf 2>/dev/null
jps                   # HDFS çalışıyorsa NameNode ve DataNode görünür
```

Beklenen çıktı:
- Java 17 kurulu.
- Maven kurulu. Yoksa: `sudo apt install -y maven`.
- Spark kuruluysa hangi sürüm olduğu not edilir. 3.5.x değilse Görev 4'te 3.5.3 kurulur.

- [ ] **Adım 2: Bellek sınırını ayarla**

`free -h` çıktısında toplam bellek 8 GB'tan azsa ve Windows makinede daha fazla RAM varsa:
1. Windows'ta `C:\Users\HP\.wslconfig` dosyasına şunu yaz:
   ```
   [wsl2]
   memory=10GB
   ```
   (Makinedeki RAM'e göre ayarla.)
2. PowerShell'de `wsl --shutdown` çalıştır ve WSL'i yeniden aç.

Kontrol: `free -h` çıktısında yeni değer görünür.

- [ ] **Adım 3: systemd'yi aç**

`ps -p 1` çıktısı `systemd` değilse, `/etc/wsl.conf` dosyasına şunu ekle:
```
[boot]
systemd=true
```
Sonra `wsl --shutdown` ile WSL'i yeniden başlat.

Kontrol: `systemctl list-units --type=service | head` hata vermeden çalışır.

---

### Görev 1: Kafka 3.9.1 ve ZooKeeper (kullanıcı çalıştırır)

**Dosyalar:**
- Oluştur: `/etc/systemd/system/zookeeper.service`, `/etc/systemd/system/kafka.service`
- Kopyala: `w9/createTopics.sh` → `$P/BIG_DATA_P3/scripts/createTopics.sh`. Bu adım Görev 5'te `BIG_DATA_P3` klasörü oluşunca yapılır. O zamana kadar `w9`'daki dosya kullanılır.

**Ürettiği:** `localhost:9092` adresinde 4 topic.

- [ ] **Adım 1: Kafka'yı indir ve kur**

```bash
cd /tmp && wget https://archive.apache.org/dist/kafka/3.9.1/kafka_2.13-3.9.1.tgz
sudo tar -xzf kafka_2.13-3.9.1.tgz -C /usr/local && sudo mv /usr/local/kafka_2.13-3.9.1 /usr/local/kafka
sudo chown -R $USER:$USER /usr/local/kafka
echo 'export KAFKA_HOME=/usr/local/kafka; export PATH=$PATH:$KAFKA_HOME/bin' >> ~/.bashrc && source ~/.bashrc
```

- [ ] **Adım 2: systemd servislerini yaz**

İki servis dosyası oluşturulur:
- `zookeeper.service`: `ExecStart=/usr/local/kafka/bin/zookeeper-server-start.sh /usr/local/kafka/config/zookeeper.properties`
- `kafka.service`: `ExecStart=/usr/local/kafka/bin/kafka-server-start.sh /usr/local/kafka/config/server.properties`, `Requires=zookeeper.service`

Her ikisinde de:
- `User=$USER` (kullanıcının adı)
- `Environment="KAFKA_HEAP_OPTS=-Xmx512m -Xms512m"`
- `Environment="JAVA_HOME=<java -XshowSettings:properties çıktısındaki java.home>"`

systemd açılamadıysa (Görev 0, Adım 3) aynı iki komut ayrı terminallerde elle çalıştırılır.

```bash
sudo systemctl daemon-reload && sudo systemctl enable --now zookeeper kafka
```

- [ ] **Adım 3: Topic'leri oluştur ve doğrula**

```bash
sh /mnt/c/Users/HP/Desktop/w9/createTopics.sh
kafka-topics.sh --list --bootstrap-server localhost:9092
```

Beklenen: `ACCOUNTING`, `OPERATIONS`, `RESEARCH`, `SALES` (başka iç topic'ler de görünebilir).

- [ ] **Adım 4: Uçtan uca dene**

1. Bir terminalde: `kafka-console-consumer.sh --topic SALES --bootstrap-server localhost:9092`
2. Diğer terminalde: `kafka-console-producer.sh --topic SALES --bootstrap-server localhost:9092`, sonra `test` yaz.

Beklenen: `test` mesajı consumer terminalinde görünür.

---

### Görev 2: POS kopyası ve departman düzeltmesi

**Dosyalar:**
- Kopyala: `w9/POSserver` → `$P/POSserver` (`target/` ve `pos.txt` hariç)
- Değiştir: `$P/POSserver/src/main/java/com/sau/Topic.java` (eşleme eklenir)
- Değiştir: `$P/POSserver/src/main/java/com/sau/Main.java` (`int deptno = (r.nextInt(4)+1)*10;` satırı)
- Değiştir: `$P/POSserver/pom.xml` (`junit-jupiter:5.10.2` test bağımlılığı ve `maven-surefire-plugin:3.2.5` eklenir)
- Test: `$P/POSserver/src/test/java/com/sau/TopicTest.java`

**Ürettiği:** `public static String Topic.forEmpno(int empno)`. Bilinmeyen empno için `IllegalArgumentException` fırlatır.

- [ ] **Adım 1: Başarısız olan testi yaz**

```java
class TopicTest {
    @Test void scottIsResearch()   { assertEquals("RESEARCH",   Topic.forEmpno(7788)); }
    @Test void kingIsAccounting()  { assertEquals("ACCOUNTING", Topic.forEmpno(7839)); }
    @Test void allenIsSales()      { assertEquals("SALES",      Topic.forEmpno(7499)); }
    @Test void unknownEmpnoThrows(){ assertThrows(IllegalArgumentException.class, () -> Topic.forEmpno(1234)); }
}
```

- [ ] **Adım 2: Testi çalıştır, derleme hatası alınmalı**

Komut: `cd $P/POSserver && mvn -q test`
Beklenen: `forEmpno` metodu bulunamadığı için derleme hatası.

- [ ] **Adım 3: Eşlemeyi yaz**

`Topic.java` içine `emp.csv`'den alınan 14 çalışanlık sabit bir `Map<Integer,Integer> EMP_DEPT` ekle:
- 10: 7782, 7839, 7934
- 20: 7369, 7566, 7788, 7876, 7902
- 30: 7499, 7521, 7654, 7698, 7844, 7900

`forEmpno` metodu `getTopic(EMP_DEPT.get(empno))` döner.

`Main.java` içinde rastgele `deptno` satırı kaldırılır. `ProducerRecord` artık `Topic.forEmpno(userids.get(i))` kullanır. Hocanın kodunun geri kalanı (kayıt biçimi, saniyede bir gönderim) değişmez.

- [ ] **Adım 4: Testi ve canlı akışı doğrula**

1. Komut: `mvn -q test`. Beklenen: 4 test geçer.
2. `mvn -q compile exec:java` ile POS'u çalıştır. Ayrı bir terminalde `kafka-console-consumer.sh --topic RESEARCH --bootstrap-server localhost:9092` aç.

Beklenen: RESEARCH topic'inde sadece 7369, 7566, 7788, 7876 ve 7902 numaralı çalışanların kayıtları görünür.

---

### Görev 3: Cassandra 5.0 ve şema (kullanıcı çalıştırır, şema dosyasını ajan yazar)

**Dosyalar:** Oluştur: `$P/BIG_DATA_P3/scripts/cassandra-schema.cql`. Klasör henüz yoksa sadece `scripts/` oluşturulur. Dosyanın içeriği tasarım belgesi §6.2'deki şemanın birebir aynısıdır.

**Ürettiği:** `pos.expenses` tablosu. Sütunlar: `empno int, date_time timestamp, description text, type text, count int, payment decimal, topic text`. `PRIMARY KEY ((empno), date_time)`, sıralama `date_time DESC`.

- [ ] **Adım 1: Cassandra'yı Apache apt deposundan kur**

```bash
echo "deb [signed-by=/etc/apt/keyrings/apache-cassandra.asc] https://debian.cassandra.apache.org 50x main" | sudo tee /etc/apt/sources.list.d/cassandra.sources.list
sudo mkdir -p /etc/apt/keyrings && curl -o - https://downloads.apache.org/cassandra/KEYS | sudo tee /etc/apt/keyrings/apache-cassandra.asc >/dev/null
sudo apt update && sudo apt install -y cassandra
```

- [ ] **Adım 2: Belleği sınırla ve servisi başlat**

`/etc/cassandra/cassandra-env.sh` dosyasında `MAX_HEAP_SIZE="1G"` ve `HEAP_NEWSIZE="200M"` satırlarının yorum işaretini kaldır, değerleri bunlarla ayarla.

```bash
sudo systemctl restart cassandra; sleep 40; nodetool status
```

Beklenen: düğümün durumu `UN` (Up/Normal).

- [ ] **Adım 3: Şemayı yükle ve doğrula**

```bash
cqlsh -f $P/BIG_DATA_P3/scripts/cassandra-schema.cql
cqlsh -e "DESCRIBE TABLE pos.expenses"
```

Beklenen: tablo, `PRIMARY KEY (empno, date_time)` ve `CLUSTERING ORDER BY (date_time DESC)` ile listelenir.

---

### Görev 4: Spark 3.5.3 ve akış işi `stream.scala`

**Dosyalar:**
- Oluştur: `$P/BIG_DATA_P3/scripts/stream.scala`
- Oluştur: `$P/BIG_DATA_P3/scripts/run-stream.sh`

**Kullandığı:** Görev 1'deki topic'ler, Görev 3'teki `pos.expenses` tablosu.

- [ ] **Adım 1: Spark'ı kur**

Görev 0'da Spark 3.5.x bulunduysa bu adım atlanır.

```bash
cd /tmp && wget https://archive.apache.org/dist/spark/spark-3.5.3/spark-3.5.3-bin-hadoop3.tgz
sudo tar -xzf spark-3.5.3-bin-hadoop3.tgz -C /usr/local && sudo rm -rf /usr/local/spark && sudo mv /usr/local/spark-3.5.3-bin-hadoop3 /usr/local/spark
sudo chown -R $USER:$USER /usr/local/spark
grep -q SPARK_HOME ~/.bashrc || echo 'export SPARK_HOME=/usr/local/spark; export PATH=$PATH:$SPARK_HOME/bin:$SPARK_HOME/sbin' >> ~/.bashrc
source ~/.bashrc; spark-submit --version
```

Beklenen çıktı: `version 3.5.3` ve `Scala version 2.12`.

- [ ] **Adım 2: `stream.scala` dosyasını yaz**

Hocanın `pro3.scala` dosyasından şu değişikliklerle uyarlanır:
- Kafka okuma:
  - `subscribe` = `"ACCOUNTING,RESEARCH,SALES,OPERATIONS"`, tek bir `option` çağrısıyla
  - `startingOffsets` = `"earliest"`
  - `failOnDataLoss` = `"false"`
- Okunan sütunlar: `CAST(value AS STRING) AS line` ve `topic`.
- Ayrıştırma: `split(line, ",")` ile bölünür ve her alana `trim` uygulanır. Sonuç sütunları:
  - `empno` (int)
  - `date_time` (`to_timestamp`)
  - `description`, `type` (string)
  - `count` (int)
  - `payment` (`decimal(10,2)`)
  - `topic`
- Bozuk satırlar: parça sayısı 6 değilse veya `empno`, `date_time` ya da `payment` null kalırsa satır `filter` ile atılır.
- Yazma: `writeStream.foreachBatch` içinde `batchDF.write.format("org.apache.spark.sql.cassandra").options(Map("keyspace"->"pos","table"->"expenses")).mode("append").save()`. Her batch'te `println(s"batch $id: ${batchDF.count()} rows")` yazdırılır.
- `checkpointLocation` = `/home/$USER/p3-checkpoint`.
- Dosya `query.awaitTermination()` ile biter.

`run-stream.sh` içeriği:
```bash
spark-shell --driver-memory 1g --packages org.apache.spark:spark-sql-kafka-0-10_2.12:3.5.3,com.datastax.spark:spark-cassandra-connector_2.12:3.5.1 \
  --conf spark.cassandra.connection.host=127.0.0.1 --conf spark.sql.shuffle.partitions=2 -i "$(dirname "$0")/stream.scala"
```

- [ ] **Adım 3: Canlı akışı doğrula**

POS (Görev 2) çalışırken `sh run-stream.sh` komutunu çalıştır. Yaklaşık 30 saniye sonra:

```bash
cqlsh -e "SELECT count(*) FROM pos.expenses"
cqlsh -e "SELECT * FROM pos.expenses WHERE empno=7788 LIMIT 3"
```

Beklenen:
- Sayı birkaç saniye arayla tekrar sorulduğunda artıyor.
- 7788'in satırlarında `topic = RESEARCH`, `payment` iki ondalıklı ve `date_time` dolu.

**Kontrol edilecek bir nokta:** POS'un ürettiği nanosaniyeli tarihi (`...T11:23:26.647738045`) `to_timestamp` null döndürürse, satırlar filtreye takılıp hiç yazılmaz. Bu durumda tarih önce `substring(…, 1, 26)` ile mikrosaniyeye kısaltılır.

- [ ] **Adım 4: Bozuk mesaj testi (İnceleme Odağı 4)**

1. `kafka-console-producer.sh --topic SALES --bootstrap-server localhost:9092` aç ve `merhaba` yaz.
2. Akış terminalinde batch satırlarının devam ettiğini gözle.
3. 10 saniye sonra count sorgusunu tekrar çalıştır.

Beklenen: iş çökmedi ve satır sayısı artmaya devam ediyor.

- [ ] **Adım 5: Yeniden başlatma testi (İnceleme Odağı 5)**

1. POS'u durdur.
2. `SELECT count(*)` ile satır sayısını not et (N).
3. Akış işini Ctrl+C ile durdur ve `run-stream.sh` ile yeniden başlat.
4. 20 saniye bekle, sayıyı tekrar sor.

Beklenen: sayı hâlâ N. Kayıtlar tekrar yazılmadı.

---

### Görev 5: `BIG_DATA_P3` iskeleti, Postgres verisi ve emp/dept entity'leri

**Dosyalar:**
- Kopyala: `$P/BIG_DATA_P2` → `$P/BIG_DATA_P3` (`.git`, `.gradle`, `build` hariç). Görev 3 ve 4'te oluşturulan `scripts/` klasörü korunur, üzerine yazılmaz.
- Sil: `ChatController`, `ReservationController`, `dto/*`, `entity/{Place,Reservation,Student}`, `repository/*`, `OllamaService`, `ReservationService`, `StudentService`, `templates/{chat,edit}.html`
- Değiştir: `build.gradle`
  - `spring-boot-starter-data-redis` ve redis test starter'ı kaldırılır.
  - `description = 'BIG_DATA_P3'`
- Değiştir: `application.properties`
  - Redis ve Ollama blokları silinir.
  - `spring.datasource.url=jdbc:postgresql://localhost:5432/swe307_project3`
  - `spring.jpa.hibernate.ddl-auto=validate`
- Oluştur: `database/schema.sql`, `database/data.sql`
  - `dept(deptno int PK, dname varchar(14), loc varchar(13))`
  - `emp(empno int PK, ename varchar(10), job varchar(9), mgr int NULL, hiredate date, sal numeric(7,2), comm numeric(7,2) NULL, deptno int REFERENCES dept, img varchar(64))`
  - 14 + 4 satır. KING için `mgr = NULL`, boş komisyonlar `NULL`.
- Oluştur: `entity/Emp.java`, `entity/Dept.java`, `repository/EmpRepository.java`, `repository/DeptRepository.java`
- Test: `src/test/java/com/sau/backend/repository/EmpRepositoryTest.java` (`@SpringBootTest`, gerçek Postgres'e bağlanır)

**Ürettiği:**
- `Emp`: `Integer empno, String ename, String job, Integer mgr, LocalDate hiredate, BigDecimal sal, BigDecimal comm, Integer deptno, String img`
- `Dept`: `Integer deptno, String dname, String loc`
- `EmpRepository extends JpaRepository<Emp,Integer>`, ek metot: `Optional<Emp> findFirstByEnameIgnoreCase(String ename)`
- `DeptRepository extends JpaRepository<Dept,Integer>`

- [ ] **Adım 1: Veritabanını oluştur ve veriyi yükle (kullanıcı)**

```bash
sudo -u postgres psql -c "CREATE DATABASE swe307_project3"
psql -h localhost -U postgres -d swe307_project3 -f database/schema.sql -f database/data.sql
psql -h localhost -U postgres -d swe307_project3 -c "select count(*), count(mgr), count(comm) from emp"
```

Beklenen: `14 | 13 | 4`.

- [ ] **Adım 2: Başarısız olan testi yaz**

```java
@Test void loadsAll14()           { assertEquals(14, empRepository.count()); }
@Test void kingHasNoManager()     { assertNull(empRepository.findById(7839).orElseThrow().getMgr()); }
@Test void findsNameIgnoringCase(){ assertEquals(7788, empRepository.findFirstByEnameIgnoreCase("scott").orElseThrow().getEmpno()); }
@Test void deptOfScottIsResearch(){ assertEquals("RESEARCH", deptRepository.findById(20).orElseThrow().getDname()); }
```

- [ ] **Adım 3: Testi çalıştır, başarısız olmalı**

Komut: `./gradlew test --tests '*EmpRepositoryTest'`
Beklenen: `Emp` sınıfı bulunamadığı için derleme hatası.

- [ ] **Adım 4: Entity ve repository'leri yaz**

Proje 2'deki `Student` sınıfının kalıbı kullanılır (Lombok `@Getter/@Setter/@NoArgsConstructor`, `@Entity @Table(name="emp")`).

- [ ] **Adım 5: Testleri çalıştır, geçmeli**

Komut: `./gradlew test`
Beklenen: 4 test geçer ve uygulama açılırken Redis veya Ollama hatası çıkmaz.

- [ ] **Adım 6: Git'i başlat ve commit et**

```bash
git init && git add . && git commit -m "feat: P3 iskeleti, emp/dept Postgres"
```

Not: WSL'de `/mnt/c` üzerinde git sorunsuz çalışır. Uzak depo (remote) bağlantısını kullanıcı kendisi yapar.

---

### Görev 6: Spark'ı Spring Boot içinde çalıştırma — smoke test (zaman sınırı yaklaşık 2 saat)

**Dosyalar:**
- Değiştir: `build.gradle`
- Oluştur: `config/SparkConfig.java`
- Değiştir: `application.properties`. Eklenecekler: `spark.master=local[*]`, `spark.app-name=P3-Web`, `cassandra.host=127.0.0.1`, `cassandra.keyspace=pos`, `cassandra.table=expenses`
- Test: `src/test/java/com/sau/backend/SparkSmokeTest.java`

**Ürettiği:** `SparkSession` bean'i (`@Bean(destroyMethod="stop")`).

- [ ] **Adım 1: Başarısız olan testi yaz**

```java
@SpringBootTest class SparkSmokeTest {
    @Autowired SparkSession spark;
    @Test void readsCassandraTable() {
        long n = spark.read().format("org.apache.spark.sql.cassandra")
            .option("keyspace","pos").option("table","expenses").load().count();
        assertTrue(n >= 0);
    }
}
```

- [ ] **Adım 2: Testi çalıştır, başarısız olmalı**

Komut: `./gradlew test --tests '*SparkSmokeTest'`
Beklenen: `SparkSession` bean'i bulunamadığı için hata.

- [ ] **Adım 3: Bağımlılıkları ve `SparkConfig`'i ekle**

`build.gradle`'a eklenecekler:

- Bağımlılıklar:
  - `org.apache.spark:spark-core_2.12:3.5.3`
  - `org.apache.spark:spark-sql_2.12:3.5.3`
  - `com.datastax.spark:spark-cassandra-connector_2.12:3.5.1`
- Tüm konfigürasyonlardan hariç tut: `org.apache.logging.log4j:log4j-slf4j2-impl`
- Jackson 2 sabitleme:
  ```groovy
  resolutionStrategy.eachDependency {
      if ((requested.group == 'com.fasterxml.jackson.core' && requested.name != 'jackson-annotations')
          || requested.group == 'com.fasterxml.jackson.module'
          || requested.group == 'com.fasterxml.jackson.datatype') {
          useVersion '2.15.2'
      }
  }
  ```
  Açıklama: `jackson-annotations`'a dokunulmaz, çünkü Spring Boot 4'ün kullandığı Jackson 3 bu paketi paylaşıyor.
- `tasks.named('bootRun')` ve `tasks.named('test')` için `jvmArgs`:
  - `-Xmx1g`
  - Spark'ın Java 17'de istediği `--add-opens` bayrakları:
    ```
    java.base/java.lang, java.lang.invoke, java.lang.reflect, java.io, java.net,
    java.nio, java.util, java.util.concurrent, java.util.concurrent.atomic,
    sun.nio.ch, sun.nio.cs, sun.security.action, sun.util.calendar
    ```
    Her biri `--add-opens=<modül>/<paket>=ALL-UNNAMED` biçiminde, `<modül>` her zaman `java.base`.

`SparkConfig`, `SparkSession.builder()` ile oturumu oluşturur. Değerler `application.properties`'ten gelir:
- `master`, `appName`
- `spark.cassandra.connection.host`
- `spark.ui.enabled=false`
- `spark.sql.shuffle.partitions=2`

- [ ] **Adım 4: Testi çalıştır, geçene kadar sırayla düzelt**

Komut: `./gradlew test --tests '*SparkSmokeTest'`
Beklenen: PASS.

Bilinen hatalar ve çözümleri, sırayla denenecek:

| Hata | Çözüm |
|---|---|
| `NoClassDefFoundError: javax/servlet/...` | `implementation 'javax.servlet:javax.servlet-api:4.0.1'` ekle |
| `Scala module 2.15.x requires Jackson Databind ...` | Jackson sabitleme kuralının uygulandığını `./gradlew dependencies --configuration runtimeClasspath \| grep jackson` ile kontrol et |
| `log4j-slf4j2-impl cannot be present with log4j-to-slf4j` | Hariç tutma kuralı eksik |
| Hadoop `NoSuchMethodError` | Spark'ın getirdiği `org.apache.hadoop:hadoop-client-api` ve `hadoop-client-runtime`'ı hariç tut |

Zaman sınırı aşılırsa:
1. `org.springframework.boot` eklentisini `3.5.6` sürümüne düşür.
2. `starter-webmvc` → `starter-web` değiştir.
3. Testi tekrar çalıştır.

Bu da geçmezse **dur ve kullanıcıya B yaklaşımını sor.**

- [ ] **Adım 5: Commit et**

```bash
git add -A && git commit -m "feat: Spring Boot içinde SparkSession + Cassandra bağlayıcısı"
```

---

### Görev 7: `ExpenseService`: Spark ile toplam ve son harcamalar

**Dosyalar:**
- Oluştur: `service/ExpenseService.java`, `dto/ExpenseRow.java`
- Test: `src/test/java/com/sau/backend/service/ExpenseServiceTest.java`. Bu test gerçek Cassandra'ya bağlanır ve tabloda gerçek POS'ta olmayan 9991 ve 9992 numaralı test çalışanlarını kullanır.

**Kullandığı:** Görev 6'daki `SparkSession` bean'i.

**Ürettiği:**
- `record ExpenseRow(LocalDateTime dateTime, String description, String type, int count, BigDecimal payment)`
- `BigDecimal ExpenseService.totalFor(int empno)`: kayıt yoksa `0.00` döner, ölçek (scale) her zaman 2.
- `List<ExpenseRow> ExpenseService.recentFor(int empno, int limit)`: en yeni kayıt başta.

- [ ] **Adım 1: Başarısız olan testi yaz**

- `@BeforeEach`: Spark ile 9991 numarası için üç satır yazılır:
  - `10.10`, tarih `2026-01-01T10:00`
  - `20.20`, tarih `2026-01-01T11:00`
  - `0.05`, tarih `2026-01-01T12:00`
- `@AfterEach`: test satırları temizlenir. Bunun için bağlayıcının içinde gelen Java sürücüsü kullanılır: `CqlSession` ile `DELETE FROM pos.expenses WHERE empno IN (9991,9992)`.

```java
@Test void sumsPayments()            { assertEquals(new BigDecimal("30.35"), expenseService.totalFor(9991)); }
@Test void noExpensesGivesZero()     { assertEquals(new BigDecimal("0.00"),  expenseService.totalFor(9992)); }  // İnceleme Odağı 1
@Test void recentIsNewestFirst()     { var r = expenseService.recentFor(9991, 2);
                                       assertEquals(2, r.size());
                                       assertEquals(new BigDecimal("0.05"), r.get(0).payment()); }
@Test void recentEmptyForNoExpenses(){ assertTrue(expenseService.recentFor(9992, 10).isEmpty()); }
```

- [ ] **Adım 2: Testi çalıştır, başarısız olmalı**

Komut: `./gradlew test --tests '*ExpenseServiceTest'`
Beklenen: derleme hatası.

- [ ] **Adım 3: Servisi yaz**

- `totalFor`: `load().filter(col("empno").equalTo(empno)).agg(sum("payment"))`. Sonuç null ise sıfır döner. `setScale(2, HALF_UP)` uygulanır.
- `recentFor`: aynı filtre, ardından `orderBy(col("date_time").desc()).limit(limit).collectAsList()` ve satırlar `ExpenseRow` nesnelerine çevrilir.
- Keyspace ve tablo adları `application.properties`'ten okunur.

- [ ] **Adım 4: Testi çalıştır, geçmeli**

Komut: aynı test komutu. Beklenen: 4 test geçer.

- [ ] **Adım 5: Commit et**

---

### Görev 8: `EmpService`: sayfa için görünüm modeli

**Dosyalar:**
- Oluştur: `service/EmpService.java`, `dto/EmpView.java`
- Test: `src/test/java/com/sau/backend/service/EmpServiceTest.java`. Gerçek Postgres kullanılır, `ExpenseService` ise `@MockitoBean` ile taklit edilir.

**Kullandığı:**
- Görev 5: `EmpRepository`, `DeptRepository`
- Görev 7: `ExpenseService.totalFor`, `ExpenseService.recentFor`

**Ürettiği:**
- `record EmpView(int empno, String ename, String job, String managerName, BigDecimal sal, BigDecimal comm, String dname, String img, BigDecimal totalExpense, List<ExpenseRow> recent)`
  - `managerName` ve `comm` null olabilir.
- `List<Emp> EmpService.listAll()`: `ename`'e göre sıralı.
- `Optional<Integer> EmpService.findEmpnoByName(String name)`: önce `trim` yapılır, boş girdi için `Optional.empty()` döner.
- `Optional<EmpView> EmpService.view(int empno)`: `recent` için limit 10.

- [ ] **Adım 1: Başarısız olan testi yaz**

Mock ayarı: `totalFor(anyInt())` → `new BigDecimal("123.45")`, `recentFor(anyInt(), eq(10))` → `List.of()`.

```java
@Test void scottView() {
    var v = empService.view(7788).orElseThrow();
    assertEquals("SCOTT", v.ename());
    assertEquals("JONES", v.managerName());
    assertEquals("RESEARCH", v.dname());
    assertNull(v.comm());
    assertEquals(new BigDecimal("123.45"), v.totalExpense());
    assertEquals("scott.jpg", v.img());
}
@Test void kingHasNoManagerName()   { assertNull(empService.view(7839).orElseThrow().managerName()); }       // İnceleme Odağı 2
@Test void searchTrimsAndIgnoresCase(){ assertEquals(Optional.of(7788), empService.findEmpnoByName("  scott ")); } // İnceleme Odağı 3
@Test void searchUnknownIsEmpty()   { assertTrue(empService.findEmpnoByName("nobody").isEmpty()); }
@Test void searchBlankIsEmpty()     { assertTrue(empService.findEmpnoByName("   ").isEmpty()); }
@Test void unknownEmpnoIsEmpty()    { assertTrue(empService.view(1).isEmpty()); }
@Test void listsAll14()             { assertEquals(14, empService.listAll().size()); }
```

- [ ] **Adım 2: Testi çalıştır, başarısız olmalı**

- [ ] **Adım 3: Servisi yaz**

- Yönetici adı: `emp.getMgr()` null değilse `empRepository.findById(mgr)` ile bulunur.
- Departman adı: `deptRepository.findById(deptno)` ile bulunur.
- **Departman hiçbir zaman Cassandra'daki `topic` sütunundan alınmaz.**

- [ ] **Adım 4: Testi çalıştır, geçmeli** (7 test)

- [ ] **Adım 5: Commit et**

---

### Görev 9: `EmpController` ve Thymeleaf sayfaları

**Dosyalar:**
- Oluştur: `controller/EmpController.java`
- Değiştir: `templates/index.html` (Proje 2'deki dosya baştan yazılır)
- Oluştur: `templates/emp.html`
- Test: `src/test/java/com/sau/backend/controller/EmpControllerTest.java` (`@WebMvcTest(EmpController.class)`, `EmpService` mock)

**Kullandığı:** Görev 8'deki `EmpService`. Proje 2'deki `ImageController` (`/images/{fileName}`) değişmeden kalır.

**Rotalar:**
- `GET /`: model `emps` (liste), şablon `index`.
- `GET /search?name=…`: çalışan bulunursa `redirect:/emp/{empno}`. Bulunamazsa `index` şablonu, `emps` listesi ve `notFound = name` ile gösterilir.
- `GET /emp/{empno}`: model `emp` (EmpView), şablon `emp`. Çalışan yoksa 404 döner (`ResponseStatusException(NOT_FOUND)`).

**Sayfa içeriği** (tasarım belgesi §6.4):
- `index.html`: arama formu (`GET /search`, alan adı `name`) ve her çalışan için `/emp/{empno}` bağlantısı. `notFound` doluysa şu metin gösterilir: `"<name>" adlı çalışan bulunamadı`.
- `emp.html`, sırasıyla şu alanları gösterir:
  - `<img src="/images/{img}">`
  - ename, Yönetici (null ise boş), Maaş
  - Komisyon (null ise `–`)
  - Departman
  - Toplam harcama, `#numbers.formatDecimal(emp.totalExpense,1,'COMMA',2,'POINT')` ile biçimlendirilmiş
  - Son harcamalar tablosu (tarih, açıklama, tür, adet, tutar). Liste boşsa "Henüz harcama yok" yazar.

- [ ] **Adım 1: Başarısız olan testi yaz**

```java
@Test void indexListsEmployees()  { /* listAll → [SCOTT]; GET / → 200, içerik "SCOTT" */ }
@Test void searchRedirects()      { /* findEmpnoByName("scott") → 7788; GET /search?name=scott → 3xx, Location "/emp/7788" */ }
@Test void searchNotFound()       { /* findEmpnoByName → empty; GET /search?name=xyz → 200, içerik "bulunamadı" */ }
@Test void kingPageRenders()      { /* view(7839) → managerName null, comm null, total 0.00, recent []; GET /emp/7839 → 200,
                                       içerik "KING", "–", "0.00", "Henüz harcama yok" */ }     // İnceleme Odağı 1 ve 2
@Test void unknownEmpIs404()      { /* view(1) → empty; GET /emp/1 → 404 */ }
```

Her test, yorumdaki mock ayarını ve beklentiyi MockMvc ile kodlar. Beklenen değerler yorumlardakilerin birebir aynısıdır.

- [ ] **Adım 2: Testi çalıştır, başarısız olmalı**
- [ ] **Adım 3: Controller'ı ve şablonları yaz**
- [ ] **Adım 4: Testi çalıştır, geçmeli** (5 test). Ardından tüm testleri çalıştır: `./gradlew test`
- [ ] **Adım 5: Commit et**

---

### Görev 10: Fotoğraflar, başlatma/durdurma betikleri ve uçtan uca prova

**Dosyalar:**
- Oluştur: `scripts/load-images.sh`
  - Hocanın deposundaki `images.zip` dosyasını indirir: `https://github.com/ozmen54/SWE307-2026/raw/main/images.zip`
  - `unzip` ile açar.
  - `hdfs dfs -mkdir -p /images && hdfs dfs -put -f *.jpg /images`
- Oluştur: `scripts/start-all-p3.sh`. Başlatma sırası:
  1. HDFS (`start-dfs.sh`)
  2. `systemctl start zookeeper kafka cassandra postgresql`
  3. Cassandra hazır olana kadar `cqlsh -e 'select now() from system.local'` döngüsüyle bekle
  4. Durum özeti yazdır
  - POS, akış işi ve Spring Boot ayrı terminallerde başlatılır, betik bunları yazdırır:
    - `cd $P/POSserver && mvn -q exec:java`
    - `sh scripts/run-stream.sh`
    - `./gradlew bootRun`
- Oluştur: `scripts/stop-all-p3.sh`. Başlatmanın tersi sırada durdurur.
- Kopyala: `w9/createTopics.sh` → `scripts/createTopics.sh`

- [ ] **Adım 1: Fotoğrafları yükle ve kontrol et**

```bash
sh scripts/load-images.sh && hdfs dfs -ls /images | wc -l
```

Beklenen: en az 14 dosya. Dosya adları `emp.img` sütunuyla eşleşiyor, örneğin `scott.jpg`.

Eşleşmiyorsa (örneğin dosya adları büyük harfle başlıyorsa) `data.sql`'deki `img` değerleri HDFS'teki adlara göre düzeltilir.

- [ ] **Adım 2: Uçtan uca prova**

WSL'i sıfırdan aç (`wsl --shutdown`), sonra:
1. `start-all-p3.sh` çalıştır.
2. POS'u, akış işini ve Spring Boot'u ayrı terminallerde başlat.

Tarayıcıda `http://localhost/` (nginx) ya da `http://localhost:8080/` adresini aç:
- 14 çalışan listeleniyor.
- `scott` araması `/emp/7788` sayfasına gidiyor.
- Fotoğraf, JONES, 3000, "–", RESEARCH görünüyor.
- Sayfa 10 saniye arayla yenilendiğinde toplam artıyor (POS 7788 için kayıt ürettiyse).
- `/emp/7839` sayfasında yönetici alanı boş.
- `xyz` araması "bulunamadı" mesajı veriyor.
- `free -h` çıktısında swap (takas alanı) kullanımı düşük.

- [ ] **Adım 3: README ekle ve commit et**

`README.md` dosyası, `scripts/` altındaki betiklerin hangi sırayla çalıştırılacağını anlatır. Gösterimde kopya kâğıdı olarak kullanılır.

```bash
git add -A && git commit -m "feat: fotoğraflar, başlat/durdur betikleri, README"
```
