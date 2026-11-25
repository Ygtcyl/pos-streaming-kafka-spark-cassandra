package com.sau.backend.service;

import com.sau.backend.dto.ExpenseRow;
import lombok.RequiredArgsConstructor;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.sum;

/** Harcamalar Spark ile Cassandra'dan okunur; toplam Spark'ta hesaplanır (ödev: "calculations will be done in Spark"). */
@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final SparkSession spark;

    @Value("${cassandra.keyspace}")
    private String keyspace;

    @Value("${cassandra.table}")
    private String table;

    /** empno partition key olduğu için bu filtre Cassandra'ya iletilir; yalnız o kişinin satırları okunur. */
    private Dataset<Row> expensesOf(int empno) {
        return spark.read()
                .format("org.apache.spark.sql.cassandra")
                .option("keyspace", keyspace)
                .option("table", table)
                .load()
                .filter(col("empno").equalTo(empno));
    }

    /** Toplam harcama; hiç kaydı yoksa 0.00. */
    public BigDecimal totalFor(int empno) {
        Row r = expensesOf(empno).agg(sum("payment")).first();
        BigDecimal total = r.isNullAt(0) ? BigDecimal.ZERO : r.getDecimal(0);
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    /** En yeni harcamalar başta olmak üzere en fazla {@code limit} kayıt. */
    public List<ExpenseRow> recentFor(int empno, int limit) {
        return expensesOf(empno)
                .orderBy(col("date_time").desc())
                .limit(limit)
                .select("date_time", "description", "type", "count", "payment")
                .collectAsList()
                .stream()
                .map(r -> new ExpenseRow(
                        r.getTimestamp(0).toLocalDateTime(),
                        r.getString(1),
                        r.getString(2),
                        r.isNullAt(3) ? 0 : r.getInt(3),
                        r.getDecimal(4).setScale(2, RoundingMode.HALF_UP)))
                .toList();
    }
}
