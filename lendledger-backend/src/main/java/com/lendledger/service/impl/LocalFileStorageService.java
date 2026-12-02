package com.lendledger.service.impl;

import com.lendledger.exception.FileStorageException;
import com.lendledger.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/**
 * Saves images in the local "uploads" folder.
 * <ul>
 *   <li>Only JPG, PNG, GIF and WEBP are accepted.</li>
 *   <li>Each file gets a random UUID name, so users cannot overwrite each other's
 *       files or use tricks like "../../" in the file name.</li>
 *   <li>Max size (5 MB) is set in application.properties.</li>
 * </ul>
 */
@Service
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);
    private static final String URL_PREFIX = "/uploads/";

    /** content type -> file extension */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/gif", ".gif",
            "image/webp", ".webp"
    );

    private final Path rootDir;

    public LocalFileStorageService(@Value("${app.upload.dir}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootDir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create upload folder " + rootDir, e);
        }
    }

    @Override
    public String storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("Please choose a photo to upload");
        }
        String extension = ALLOWED_TYPES.get(file.getContentType());
        if (extension == null) {
            throw new FileStorageException("Only JPG, PNG, GIF or WEBP images are allowed");
        }

        Path targetDir = rootDir.resolve(folder).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw new FileStorageException("Invalid upload folder");
        }

        String fileName = UUID.randomUUID() + extension;
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(targetDir);
            Files.copy(in, targetDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileStorageException("Could not save the photo, please try again", e);
        }
        return URL_PREFIX + folder + "/" + fileName;
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) {
            return;
        }
        Path file = rootDir.resolve(url.substring(URL_PREFIX.length())).normalize();
        if (!file.startsWith(rootDir)) {
            return;   // never delete anything outside the uploads folder
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Could not delete file {}: {}", file, e.getMessage());
        }
    }
}
