package com.sau.backend.config;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.io.IOException;
import java.net.URI;

@org.springframework.context.annotation.Configuration
public class HdfsConfig {

    @Bean(destroyMethod = "close")
    public FileSystem fileSystem(@Value("${hdfs.uri}") String uri) throws IOException {
        Configuration conf = new Configuration();
        conf.set("fs.defaultFS", uri);
        conf.set("fs.hdfs.impl", "org.apache.hadoop.hdfs.DistributedFileSystem");
        conf.set("dfs.replication", "1"); // Single-node setup
        return FileSystem.get(URI.create(uri), conf);
    }
}
