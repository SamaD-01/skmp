package com.samad.skillMapr_api.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.samad.skillMapr_api.exceptions.ApiException;

/** Access to the authenticated principal and its tenant scope. */
@Component
public class CurrentUser {

    public AuthUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthUser user)) {
            throw ApiException.unauthorized();
        }
        return user;
    }

    /** Company scope of a tenant user; fails for platform admins, who have no tenant. */
    public Long requireCompanyId() {
        Long companyId = get().companyId();
        if (companyId == null) {
            throw ApiException.forbidden("This operation requires a company account");
        }
        return companyId;
    }
}
