package com.edoc.file.controller;

import com.edoc.file.entity.FileInfo;
import com.edoc.file.service.FileInfoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/office")
@RequiredArgsConstructor
public class OfficeController {

    private final FileInfoService fileService;
    private final ObjectMapper mapper = new ObjectMapper();

    @PostMapping("/callback/{fileId}")
    public ResponseEntity<Map<String, Object>> callback(@PathVariable String fileId,
                                                         @RequestBody String body) throws Exception {
        @SuppressWarnings("unchecked")
        Map<String, Object> data = mapper.readValue(body, Map.class);
        int status = data.get("status") instanceof Integer ? (int) data.get("status") : Integer.parseInt((String) data.get("status"));
        log.info("Office callback: fileId={}, status={}", fileId, status);

        // status 6 means document closed with save
        if (status == 6 || status == 2 || status == 3) {
            String downloadUrl = (String) data.get("url");
            if (downloadUrl != null && !downloadUrl.isEmpty()) {
                log.info("Downloading modified doc from: {}", downloadUrl);
                byte[] content = download(downloadUrl);
                if (content != null && content.length > 0) {
                    FileInfo file = fileService.getById(fileId);
                    if (file != null && file.getStoragePath() != null) {
                        Path path = fileService.getFileUtil().resolve(file.getStoragePath());
                        Files.write(path, content);
                        file.setSize((long) content.length);
                        fileService.updateById(file);
                        log.info("Document saved: fileId={}, size={}", fileId, content.length);
                    }
                }
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("error", 0);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/document/{fileIdWithExt}")
    public ResponseEntity<byte[]> getDocument(@PathVariable String fileIdWithExt) {
        try {
            // Strip extension if present in URL
            String fileId = fileIdWithExt.contains(".")
                ? fileIdWithExt.substring(0, fileIdWithExt.lastIndexOf('.'))
                : fileIdWithExt;
            FileInfo file = fileService.getById(fileId);
            if (file == null) return ResponseEntity.notFound().build();
            Path path = fileService.getFileUtil().resolve(file.getStoragePath());
            byte[] content = Files.readAllBytes(path);
            String mime = file.getMimeType() != null ? file.getMimeType() : "application/octet-stream";
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime)).body(content);
        } catch (Exception e) {
            log.error("Failed to get document: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    private byte[] download(String urlStr) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);
            try (InputStream is = conn.getInputStream()) {
                byte[] data = is.readAllBytes();
                log.info("Downloaded {} bytes from OnlyOffice", data.length);
                return data;
            }
        } catch (Exception e) {
            log.error("Download failed: {}", e.getMessage());
            return null;
        }
    }
}
