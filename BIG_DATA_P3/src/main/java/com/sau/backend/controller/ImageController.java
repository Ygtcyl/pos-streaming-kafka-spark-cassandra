package com.sau.backend.controller;

import com.sau.backend.service.HdfsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/** Images in the browser are read directly from HDFS. */
@RestController
@RequiredArgsConstructor
@Slf4j
public class ImageController {

    private final HdfsService hdfsService;

    @GetMapping("/images/{fileName:.+}")
    public ResponseEntity<byte[]> image(@PathVariable("fileName") String fileName) {
        if (!fileName.matches("[A-Za-z0-9._-]+") || fileName.contains("..")) {
            return ResponseEntity.badRequest().build();
        }
        try {
            if (!hdfsService.exists(fileName)) {
                return ResponseEntity.notFound().build();
            }
            MediaType type = MediaTypeFactory.getMediaType(fileName).orElse(MediaType.APPLICATION_OCTET_STREAM);
            return ResponseEntity.ok()
                    .contentType(type)
                    .cacheControl(CacheControl.noCache())
                    .body(hdfsService.read(fileName));
        } catch (IOException e) {
            log.error("HDFS read error: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
}
