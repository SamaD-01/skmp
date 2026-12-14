package com.samad.skillMapr_api.dto.User;

import com.samad.skillMapr_api.models.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Create an individual account. {@code role} and {@code companyId} are honoured only for a
 * Super Administrator; a Company Administrator always creates a collaborator (USER) in their own company.
 */
@Data
public class UserCreateRequest {
    @NotBlank @Size(min = 2, max = 255)
    private String fullName;

    @NotBlank @Email @Size(max = 255)
    private String email;

    @NotBlank @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    private String password;

    private Role role;

    private Long companyId;
}
