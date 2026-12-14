package com.samad.skillMapr_api.dto.Company;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Company (tenant) details. Credentials belong to individual users, not to the company. */
@Data
public class CompanyUpdateRequest {
    @NotBlank(message = "Company name is required")
    @Size(min = 2, max = 100, message = "Company name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email")
    private String email;

    @Size(max = 50) private String phone;
    @Size(max = 500) private String address;
    @Size(max = 255) private String website;
    @Size(max = 1000) private String description;
    @Size(max = 500) private String logo;
    @Size(max = 255) private String contactPerson;

    @Pattern(regexp = "active|inactive", message = "Status must be either 'active' or 'inactive'")
    private String status;
}
