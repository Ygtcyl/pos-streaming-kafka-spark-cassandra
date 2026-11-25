package com.sau.backend;

import org.apache.spark.sql.SparkSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class SparkSmokeTest {

    @Autowired SparkSession spark;

    @Test void readsCassandraTable() {
        long n = spark.read().format("org.apache.spark.sql.cassandra")
                .option("keyspace", "pos").option("table", "expenses")
                .load().count();
        assertTrue(n >= 0);
    }
}
