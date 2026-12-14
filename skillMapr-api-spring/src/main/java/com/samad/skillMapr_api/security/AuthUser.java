package com.samad.skillMapr_api.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.User;

/**
 * Authenticated principal, rebuilt from the database on every request.
 * {@code companyId} is the ONLY trusted source of tenant scope; it is never taken from the client.
 */
public record AuthUser(Long id, String email, Role role, Long companyId) {

    public static AuthUser from(User user) {
        return new AuthUser(user.getId(), user.getEmail(), user.getRole(),
                user.getCompany() != null ? user.getCompany().getId() : null);
    }

    public Collection<? extends GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    public boolean isSuperAdmin() { return role == Role.SUPER_ADMIN; }
    public boolean isCompanyAdmin() { return role == Role.COMPANY_ADMIN; }
    public boolean isCollaborator() { return role == Role.USER; }
}
