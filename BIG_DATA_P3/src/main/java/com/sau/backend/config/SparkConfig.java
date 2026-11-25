package com.sau.backend.config;

import org.apache.spark.sql.SparkSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Uygulama içinde yerel Spark oturumu; Cassandra'dan harcamaları okuyup toplamı hesaplamak için. */
@Configuration
public class SparkConfig {

    @Bean(destroyMethod = "stop")
    public SparkSession sparkSession(@Value("${spark.master}") String master,
                                     @Value("${spark.app-name}") String appName,
                                     @Value("${cassandra.host}") String cassandraHost) {
        return SparkSession.builder()
                .master(master)
                .appName(appName)
                .config("spark.cassandra.connection.host", cassandraHost)
                .config("spark.ui.enabled", "false")
                .config("spark.sql.shuffle.partitions", "2")
                .getOrCreate();
    }
}
