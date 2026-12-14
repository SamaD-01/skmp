package com.samad.skillMapr_api.dto.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Profile fields only. Role, company, status and password cannot be changed through this request. */
@Data
public class UserUpdateRequest {
    @NotBlank @Size(min = 2, max = 255)
    private String fullName;

    @NotBlank @Email @Size(max = 255)
    private String email;
}
