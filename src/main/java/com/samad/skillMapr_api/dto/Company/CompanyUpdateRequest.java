package com.samad.skillMapr_api.dto.Company;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CompanyUpdateRequest {
    @NotBlank(message = "Company name is required")
    @Size(min = 2, max = 100, message = "Company name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email")
    private String email;

    @NotBlank(message = "Login email is required")
    @Email(message = "Please provide a valid login email")
    private String loginEmail;

    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password; // Optional for updates

    private String phone;
    private String address;
    private String website;
    private String description;
    private String logo;
    private String contactPerson;
    private String status;
}