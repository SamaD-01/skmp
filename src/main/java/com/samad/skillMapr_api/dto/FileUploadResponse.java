package com.samad.skillMapr_api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadResponse {
    private String filename;
    private String filePath;
    private String fileUrl;
    private long fileSize;
    private String contentType;
    private String error;
}
