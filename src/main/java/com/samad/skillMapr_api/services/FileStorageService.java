package com.samad.skillMapr_api.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.samad.skillMapr_api.exceptions.ApiException;

/**
 * Local file storage. Stored names are generated (never the client filename) and every path is
 * resolved and checked to stay inside the upload directory. SVG is not accepted (script content).
 */
@Service
public class FileStorageService {

    private static final Path ROOT = Paths.get("uploads").toAbsolutePath().normalize();
    private static final Map<String, String> IMAGE_TYPES = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/gif", "gif", "image/webp", "webp");

    public String storeImage(MultipartFile file, String category) throws IOException {
        String ext = IMAGE_TYPES.get(String.valueOf(file.getContentType()).toLowerCase(Locale.ROOT));
        if (ext == null) {
            throw ApiException.badRequest("Only PNG, JPEG, GIF or WebP images are allowed");
        }
        String filename = UUID.randomUUID() + "." + ext;
        Path target = resolve(category + "/" + filename);
        Files.createDirectories(target.getParent());
        file.transferTo(target.toFile());
        return category + "/" + filename;
    }

    public byte[] loadFile(String relativePath) throws IOException {
        return Files.readAllBytes(resolve(relativePath));
    }

    public void deleteFile(String relativePath) throws IOException {
        Files.deleteIfExists(resolve(relativePath));
    }

    private Path resolve(String relativePath) {
        Path p = ROOT.resolve(relativePath).normalize();
        if (!p.startsWith(ROOT)) {
            throw ApiException.badRequest("Invalid file path");
        }
        return p;
    }
}
