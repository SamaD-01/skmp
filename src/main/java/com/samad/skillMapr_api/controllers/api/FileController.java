package com.samad.skillMapr_api.controllers.api;

import java.io.IOException;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.samad.skillMapr_api.dto.FileUploadResponse;
import com.samad.skillMapr_api.services.FileStorageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "File Management", description = "API for file upload, download, and management operations")
@SecurityRequirement(name = "Bearer Authentication")
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/upload/logo")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(
        summary = "Upload company logo",
        description = "Uploads a company logo file to the server. Only accessible by super administrators. " +
                     "Supported formats: PNG, JPG, JPEG, GIF, WEBP. Maximum file size: 5MB."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Logo uploaded successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = FileUploadResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid file format or file too large",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = FileUploadResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Super Admin role required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "413",
            description = "File too large",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error during file upload",
            content = @Content
        )
    })
    public ResponseEntity<FileUploadResponse> uploadLogo(
        @Parameter(
            description = "Logo file to upload. Supported formats: PNG, JPG, JPEG, GIF, WEBP",
            required = true
        )
        @RequestParam("file") MultipartFile file
    ) {
        try {
            // Validate file type
            if (file.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(FileUploadResponse.builder()
                        .error("File is empty")
                        .build());
            }

            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(FileUploadResponse.builder()
                        .error("Only image files are allowed")
                        .build());
            }

            String filePath = fileStorageService.storeFile(file, "company-logos");
            String fileUrl = "/api/files/" + filePath;
            
            FileUploadResponse response = FileUploadResponse.builder()
                .filename(file.getOriginalFilename())
                .filePath(filePath)
                .fileUrl(fileUrl)
                .fileSize(file.getSize())
                .contentType(file.getContentType())
                .build();
                
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(FileUploadResponse.builder()
                    .error("Failed to upload file: " + e.getMessage())
                    .build());
        }
    }

    @GetMapping("/{category}/{filename:.+}")
    @Operation(
        summary = "Download or view file",
        description = "Downloads or displays a file from the server. Files are served with appropriate content types. " +
                     "No authentication required for public files like company logos."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "File retrieved successfully",
            content = @Content(
                mediaType = "application/octet-stream",
                schema = @Schema(type = "string", format = "binary")
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "File not found",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid file path or category",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error during file retrieval",
            content = @Content
        )
    })
    public ResponseEntity<ByteArrayResource> downloadFile(
        @Parameter(
            description = "File category (e.g., 'company-logos', 'documents')",
            required = true,
            example = "company-logos"
        )
        @PathVariable String category,
        @Parameter(
            description = "Filename with extension",
            required = true,
            example = "company-logo.png"
        )
        @PathVariable String filename
    ) {
        try {
            String filePath = category + "/" + filename;
            byte[] fileData = fileStorageService.loadFile(filePath);
            
            ByteArrayResource resource = new ByteArrayResource(fileData);
            
            // Determine content type based on file extension
            String contentType = determineContentType(filename);
            
            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(fileData.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(resource);
                
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{category}/{filename:.+}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(
        summary = "Delete file",
        description = "Permanently deletes a file from the server. Only accessible by super administrators. " +
                     "This action cannot be undone."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "204",
            description = "File deleted successfully",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "File not found",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Super Admin role required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error during file deletion",
            content = @Content
        )
    })
    public ResponseEntity<Void> deleteFile(
        @Parameter(
            description = "File category (e.g., 'company-logos', 'documents')",
            required = true,
            example = "company-logos"
        )
        @PathVariable String category,
        @Parameter(
            description = "Filename with extension to delete",
            required = true,
            example = "old-logo.png"
        )
        @PathVariable String filename
    ) {
        try {
            String filePath = category + "/" + filename;
            fileStorageService.deleteFile(filePath);
            return ResponseEntity.noContent().build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private String determineContentType(String filename) {
        String lowerFilename = filename.toLowerCase();
        if (lowerFilename.endsWith(".png")) return "image/png";
        if (lowerFilename.endsWith(".jpg") || lowerFilename.endsWith(".jpeg")) return "image/jpeg";
        if (lowerFilename.endsWith(".gif")) return "image/gif";
        if (lowerFilename.endsWith(".webp")) return "image/webp";
        if (lowerFilename.endsWith(".svg")) return "image/svg+xml";
        if (lowerFilename.endsWith(".pdf")) return "application/pdf";
        if (lowerFilename.endsWith(".txt")) return "text/plain";
        if (lowerFilename.endsWith(".json")) return "application/json";
        if (lowerFilename.endsWith(".xml")) return "application/xml";
        return "application/octet-stream";
    }
}