package com.samad.skillMapr_api.dto.User;

import java.time.LocalDateTime;

import com.samad.skillMapr_api.models.User;

/** Public view of an account. Never contains password data. */
public record UserResponse(Long id, String fullName, String email, String role, boolean active,
                           Long companyId, String companyName, LocalDateTime createdAt) {

    public static UserResponse fromEntity(User u) {
        var c = u.getCompany();
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name(), u.isActive(),
                c != null ? c.getId() : null, c != null ? c.getName() : null, u.getCreatedAt());
    }
}
