package com.samad.skillMapr_api.services;

// import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final String UPLOAD_DIR = "uploads"; // relative to project root

    public String storeFile(MultipartFile file, String category) throws IOException {
        Path categoryPath = Paths.get(UPLOAD_DIR, category);
        Files.createDirectories(categoryPath); // create directory if it doesn't exist

        String filename = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path filePath = categoryPath.resolve(filename);

        file.transferTo(filePath.toFile());
        return category + "/" + filename;
    }

    public byte[] loadFile(String filePath) throws IOException {
        Path path = Paths.get(UPLOAD_DIR).resolve(filePath);
        return Files.readAllBytes(path);
    }

    public void deleteFile(String filePath) throws IOException {
        Path path = Paths.get(UPLOAD_DIR).resolve(filePath);
        Files.deleteIfExists(path);
    }
}
