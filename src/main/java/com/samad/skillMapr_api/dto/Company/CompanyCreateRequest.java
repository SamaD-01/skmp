package com.samad.skillMapr_api.dto.Company;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Creates a tenant and provisions its first individual Company Administrator account in one transaction. */
@Data
public class CompanyCreateRequest {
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
    private String status = "active";

    // ---- Initial Company Administrator (individual account) ----
    @NotBlank(message = "Administrator name is required")
    @Size(min = 2, max = 255)
    private String adminFullName;

    @NotBlank(message = "Administrator email is required")
    @Email(message = "Please provide a valid administrator email")
    private String adminEmail;

    @NotBlank(message = "Administrator password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    private String adminPassword;
}
