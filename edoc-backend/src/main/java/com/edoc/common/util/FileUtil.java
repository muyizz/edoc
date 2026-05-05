package com.edoc.common.util;

import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@Component
public class FileUtil {

    @Value("${edoc.storage.base-path:./data/edoc}")
    private String basePath;

    public String store(MultipartFile file) throws IOException {
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String uuidName = UUID.randomUUID().toString().replace("-", "");
        String ext = getExtension(file.getOriginalFilename());
        String relativePath = "files/" + dateDir + "/" + uuidName + ext;

        Path targetPath = Paths.get(basePath, relativePath);
        Files.createDirectories(targetPath.getParent());
        file.transferTo(targetPath);

        return relativePath;
    }

    public void storeAvatar(MultipartFile file, String userId) throws IOException {
        Path avatarDir = Paths.get(basePath, "avatars");
        Files.createDirectories(avatarDir);
        String ext = getExtension(file.getOriginalFilename());
        Thumbnails.of(file.getInputStream())
                .size(200, 200)
                .outputFormat("jpg")
                .toFile(avatarDir.resolve(userId + ".jpg").toFile());
    }

    public String generateThumbnail(String storagePath) throws IOException {
        Path source = Paths.get(basePath, storagePath);
        String thumbPath = storagePath.replace("files/", "thumbnails/");
        int dotIndex = thumbPath.lastIndexOf('.');
        if (dotIndex > 0) {
            thumbPath = thumbPath.substring(0, dotIndex) + "_thumb.jpg";
        }
        Path target = Paths.get(basePath, thumbPath);
        Files.createDirectories(target.getParent());
        Thumbnails.of(source.toFile())
                .size(400, 300)
                .outputFormat("jpg")
                .toFile(target.toFile());
        return thumbPath;
    }

    public Path resolve(String storagePath) {
        return Paths.get(basePath, storagePath);
    }

    public void delete(String storagePath) throws IOException {
        if (storagePath == null || storagePath.isEmpty()) return;
        Files.deleteIfExists(Paths.get(basePath, storagePath));
    }

    public String md5(MultipartFile file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] digest = md.digest(file.getBytes());
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    public String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.')).toLowerCase();
    }

    public String getContentType(String ext) {
        return switch (ext) {
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            case ".gif" -> "image/gif";
            case ".webp" -> "image/webp";
            case ".pdf" -> "application/pdf";
            case ".doc" -> "application/msword";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case ".xls" -> "application/vnd.ms-excel";
            case ".xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case ".mp4" -> "video/mp4";
            case ".mp3" -> "audio/mpeg";
            case ".zip", ".rar", ".7z" -> "application/octet-stream";
            default -> "application/octet-stream";
        };
    }
}
