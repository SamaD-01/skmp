package com.samad.skillMapr_api.services;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.auth.AuthService;
import com.samad.skillMapr_api.dto.User.UserCreateRequest;
import com.samad.skillMapr_api.dto.User.UserResponse;
import com.samad.skillMapr_api.dto.User.UserUpdateRequest;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.security.AuthUser;
import com.samad.skillMapr_api.security.CurrentUser;

import lombok.RequiredArgsConstructor;

/**
 * Account management. Rules:
 * - Super Admin: any account on the platform.
 * - Company Admin: only collaborator (USER) accounts of their own company (plus reading their company's users).
 *   Cannot create/promote admins, cannot move users between companies.
 * - Records outside the caller's scope are reported as 404 to avoid confirming that they exist.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public List<UserResponse> list(int page, int size, Long companyFilter) {
        AuthUser me = currentUser.get();
        var pageable = PageRequest.of(Math.max(page, 0), clampSize(size), Sort.by("id"));
        if (me.isSuperAdmin()) {
            var users = companyFilter != null
                    ? userRepository.findByCompanyId(companyFilter, pageable)
                    : userRepository.findAllWithCompany(pageable);
            return users.map(UserResponse::fromEntity).getContent();
        }
        return userRepository.findByCompanyId(currentUser.requireCompanyId(), pageable)
                .map(UserResponse::fromEntity).getContent();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> searchOwnCompany(String search, int page, int size) {
        Long companyId = currentUser.requireCompanyId();
        if (search != null && !search.isBlank()) {
            return userRepository.findByCompanyIdAndSearch(companyId, search.trim()).stream()
                    .map(UserResponse::fromEntity).toList();
        }
        return userRepository.findByCompanyId(companyId, PageRequest.of(Math.max(page, 0), clampSize(size), Sort.by("id")))
                .map(UserResponse::fromEntity).getContent();
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        AuthUser me = currentUser.get();
        if (me.isCollaborator() && !me.id().equals(id)) {
            throw ApiException.notFound("User");
        }
        return UserResponse.fromEntity(findVisible(id, me));
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        return UserResponse.fromEntity(userRepository.findWithCompanyById(currentUser.get().id())
                .orElseThrow(() -> ApiException.notFound("User")));
    }

    public UserResponse create(UserCreateRequest req) {
        AuthUser me = currentUser.get();
        Role role = req.getRole() == null ? Role.USER : req.getRole();
        Company company;
        if (me.isSuperAdmin()) {
            if (role == Role.SUPER_ADMIN) {
                if (req.getCompanyId() != null) {
                    throw ApiException.badRequest("A Super Administrator cannot belong to a company");
                }
                company = null;
            } else {
                if (req.getCompanyId() == null) {
                    throw ApiException.badRequest("companyId is required for company accounts");
                }
                company = companyRepository.findById(req.getCompanyId())
                        .orElseThrow(() -> ApiException.notFound("Company"));
                if (company.getStatus() == Company.CompanyStatus.ARCHIVED) {
                    throw ApiException.conflict("Cannot add accounts to an archived company");
                }
            }
        } else {
            // Company Admin: collaborators only, always in their own company.
            if (role != Role.USER) {
                throw ApiException.forbidden("Company administrators can only create collaborator accounts");
            }
            Long own = currentUser.requireCompanyId();
            if (req.getCompanyId() != null && !req.getCompanyId().equals(own)) {
                throw ApiException.forbidden("Cannot create accounts in another company");
            }
            company = companyRepository.getReferenceById(own);
        }
        return UserResponse.fromEntity(userRepository.save(newAccount(
                req.getFullName(), req.getEmail(), req.getPassword(), role, company)));
    }

    /** Builds a local account with a hashed password; used by account creation and tenant provisioning. */
    public User newAccount(String fullName, String email, String rawPassword, Role role, Company company) {
        String normalized = AuthService.normalizeEmail(email);
        if (userRepository.existsByEmail(normalized)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        return User.builder()
                .fullName(fullName.trim())
                .email(normalized)
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .company(company)
                .provider("local")
                .active(true)
                .build();
    }

    public UserResponse update(Long id, UserUpdateRequest req) {
        User user = findManageable(id, true);
        String email = AuthService.normalizeEmail(req.getEmail());
        if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        user.setFullName(req.getFullName().trim());
        user.setEmail(email);
        return UserResponse.fromEntity(user);
    }

    public UserResponse setActive(Long id, boolean active) {
        User user = findManageable(id, false);
        user.setActive(active);
        return UserResponse.fromEntity(user);
    }

    public void resetPassword(Long id, String rawPassword) {
        User user = findManageable(id, true);
        user.setPassword(passwordEncoder.encode(rawPassword));
    }

    public void delete(Long id) {
        User user = findManageable(id, false);
        userRepository.delete(user);
    }

    // ---- scope helpers ----

    private User findVisible(Long id, AuthUser me) {
        var found = me.isSuperAdmin()
                ? userRepository.findWithCompanyById(id)
                : userRepository.findByIdAndCompanyId(id, currentUser.requireCompanyId());
        return found.orElseThrow(() -> ApiException.notFound("User"));
    }

    /**
     * A user the caller may modify. Company admins may only modify collaborators of their company
     * (and, when {@code allowSelf}, their own record). Nobody may deactivate or delete themselves.
     */
    private User findManageable(Long id, boolean allowSelf) {
        AuthUser me = currentUser.get();
        User target = findVisible(id, me);
        boolean self = me.id().equals(target.getId());
        if (self && !allowSelf) {
            throw ApiException.badRequest("You cannot perform this action on your own account");
        }
        if (me.isCompanyAdmin() && !self && target.getRole() != Role.USER) {
            throw ApiException.forbidden("Company administrators can only manage collaborator accounts");
        }
        return target;
    }

    static int clampSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }
}
