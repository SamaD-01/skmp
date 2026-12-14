package com.samad.skillMapr_api.dto.Company;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class StatusUpdateRequest {
    @NotBlank(message = "Status is required")
    @Pattern(regexp = "active|inactive", message = "Status must be either 'active' or 'inactive'")
    private String status;
}