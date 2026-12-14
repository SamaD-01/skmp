package com.samad.skillMapr_api.controllers.api;

import java.io.IOException;
import java.util.Locale;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.samad.skillMapr_api.dto.FileUploadResponse;
import com.samad.skillMapr_api.services.FileStorageService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Files", description = "Company logo storage")
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/upload/logo")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<FileUploadResponse> uploadLogo(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(FileUploadResponse.builder().error("File is empty").build());
        }
        String filePath = fileStorageService.storeImage(file, "company-logos");
        return ResponseEntity.ok(FileUploadResponse.builder()
                .filename(filePath.substring(filePath.lastIndexOf('/') + 1))
                .filePath(filePath)
                .fileUrl("/api/files/" + filePath)
                .fileSize(file.getSize())
                .contentType(file.getContentType())
                .build());
    }

    @GetMapping("/{category}/{filename:.+}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable String category, @PathVariable String filename) {
        try {
            byte[] data = fileStorageService.loadFile(category + "/" + filename);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType(filename)))
                    .header("X-Content-Type-Options", "nosniff")
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                    .body(data);
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{category}/{filename:.+}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> deleteFile(@PathVariable String category, @PathVariable String filename) {
        try {
            fileStorageService.deleteFile(category + "/" + filename);
            return ResponseEntity.noContent().build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private static String contentType(String filename) {
        String f = filename.toLowerCase(Locale.ROOT);
        if (f.endsWith(".png")) return "image/png";
        if (f.endsWith(".jpg") || f.endsWith(".jpeg")) return "image/jpeg";
        if (f.endsWith(".gif")) return "image/gif";
        if (f.endsWith(".webp")) return "image/webp";
        return "application/octet-stream";
    }
}
