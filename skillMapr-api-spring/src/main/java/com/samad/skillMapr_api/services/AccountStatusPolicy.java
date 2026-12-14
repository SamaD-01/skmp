package com.samad.skillMapr_api.services;

import org.springframework.stereotype.Component;

import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.User;

/**
 * Single place deciding whether an account may authenticate (login, refresh, and every request).
 *
 * Interim policy pending product decision (AUDIT_REPORT.md Q4): a deactivated user, or any user of a
 * suspended (INACTIVE) company, is blocked immediately, including tokens already issued.
 */
@Component
public class AccountStatusPolicy {

    public boolean canAuthenticate(User user) {
        if (user == null || !user.isActive()) {
            return false;
        }
        if (user.getRole() == Role.SUPER_ADMIN) {
            return user.getCompany() == null;
        }
        return user.getCompany() != null && user.getCompany().isActive();
    }
}
