// Proje 3 — Kafka (4 departman topic'i) -> Cassandra pos.expenses
// Hocanın pro3.scala şablonundan uyarlandı. Çalıştırma: scripts/run-stream.sh
// POS kaydı: "7788, 2025-12-10T11:23:26.647738045, Cinema, Entertainment, 2, 80.00"
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

object P3Stream {
  def run(): Unit = {
    val spark = SparkSession.builder.appName("Project-3-Stream").getOrCreate()
    val checkpoint = sys.env.getOrElse("P3_CHECKPOINT", sys.props("user.home") + "/p3-checkpoint")

    val raw = spark.readStream
      .format("kafka")
      .option("kafka.bootstrap.servers", "localhost:9092")
      // Hocanın örneğinde subscribe 4 kez çağrılıyordu (sonuncusu öncekileri eziyordu); doğrusu tek liste:
      .option("subscribe", "ACCOUNTING,RESEARCH,SALES,OPERATIONS")
      .option("startingOffsets", "earliest")
      .option("failOnDataLoss", "false")
      .load()
      .selectExpr("CAST(value AS STRING) AS line", "topic")

    val parsed = raw
      .withColumn("p", split(col("line"), ","))
      .filter(size(col("p")) === 6)                      // bozuk satır (ör. "merhaba") atlanır
      .select(
        trim(col("p")(0)).cast("int").as("empno"),
        // nanosaniyeli tarih mikrosaniyeye kısaltılır (Spark timestamp hassasiyeti)
        to_timestamp(substring(trim(col("p")(1)), 1, 26)).as("date_time"),
        trim(col("p")(2)).as("description"),
        trim(col("p")(3)).as("type"),
        trim(col("p")(4)).cast("int").as("count"),
        trim(col("p")(5)).cast("decimal(10,2)").as("payment"),
        col("topic"))
      .filter(col("empno").isNotNull && col("date_time").isNotNull && col("payment").isNotNull)

    // Scala 2.12'de foreachBatch aşırı yüklemesi belirsiz olmasın diye fonksiyon tipi açık yazıldı
    val writeBatch: (DataFrame, Long) => Unit = (batch, id) => {
      val n = batch.count()
      if (n > 0) {
        batch.write
          .format("org.apache.spark.sql.cassandra")
          .options(Map("keyspace" -> "pos", "table" -> "expenses"))
          .mode("append")
          .save()
      }
      println(s"batch $id: $n rows")
    }

    val query = parsed.writeStream
      .option("checkpointLocation", checkpoint)
      .foreachBatch(writeBatch)
      .start()

    query.awaitTermination()   // Ctrl+C ile durur
  }
}

P3Stream.run()
