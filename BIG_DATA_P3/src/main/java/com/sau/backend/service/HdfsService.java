package com.sau.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

/** Writes images to HDFS and reads them from HDFS (W3-W4.pdf). */
@Service
@RequiredArgsConstructor
@Slf4j
public class HdfsService {

    private final FileSystem fs;

    @Value("${hdfs.images-dir}")
    private String imagesDir;

    public void upload(String fileName, InputStream in) throws IOException {
        Path dir = new Path(imagesDir);
        if (!fs.exists(dir)) {
            fs.mkdirs(dir);
        }
        Path target = new Path(dir, fileName);
        try (FSDataOutputStream out = fs.create(target, true)) {
            in.transferTo(out);
        }
        log.info("HDFS WRITE: {}", target);
    }

    public boolean exists(String fileName) throws IOException {
        return fs.exists(new Path(imagesDir, fileName));
    }

    public byte[] read(String fileName) throws IOException {
        Path path = new Path(imagesDir, fileName);
        try (FSDataInputStream in = fs.open(path)) {
            log.info("HDFS READ: {}", path);
            return in.readAllBytes();
        }
    }
}
