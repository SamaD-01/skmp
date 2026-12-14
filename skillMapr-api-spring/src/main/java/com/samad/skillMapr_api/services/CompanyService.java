package com.samad.skillMapr_api.services;

import com.samad.skillMapr_api.dto.User.UserResponse;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.dto.Company.CompanyCreateRequest;
import com.samad.skillMapr_api.dto.Company.CompanyResponse;
import com.samad.skillMapr_api.dto.Company.CompanyUpdateRequest;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.UserRepository;

import lombok.RequiredArgsConstructor;

/** Platform-level tenant management (Super Administrator only; enforced in the controller). */
@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {

    private static final Set<String> SORTABLE = Set.of("id", "name", "email", "status", "createdAt", "updatedAt");

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    /** Creates the tenant and its first Company Administrator atomically. */
    public CompanyResponse createCompany(CompanyCreateRequest request) {
        Company company = Company.builder()
            .name(request.getName().trim())
            .email(request.getEmail().trim())
            .phone(request.getPhone())
            .address(request.getAddress())
            .website(request.getWebsite())
            .description(request.getDescription())
            .logo(request.getLogo())
            .contactPerson(request.getContactPerson())
            .status(parseStatus(request.getStatus() == null ? "active" : request.getStatus()))
            .build();
        // Validate the admin account first so a duplicate email leaves nothing behind.
        var admin = userService.newAccount(request.getAdminFullName(), request.getAdminEmail(),
                request.getAdminPassword(), Role.COMPANY_ADMIN, company);
        companyRepository.save(company);
        userRepository.save(admin);
        return CompanyResponse.fromEntity(company);
    }

    public CompanyResponse updateCompany(Long id, CompanyUpdateRequest request) {
        Company company = findNotArchived(id);
        company.setName(request.getName().trim());
        company.setEmail(request.getEmail().trim());
        company.setPhone(request.getPhone());
        company.setAddress(request.getAddress());
        company.setWebsite(request.getWebsite());
        company.setDescription(request.getDescription());
        company.setLogo(request.getLogo());
        company.setContactPerson(request.getContactPerson());
        if (request.getStatus() != null) {
            company.setStatus(parseStatus(request.getStatus()));
        }
        return CompanyResponse.fromEntity(company);
    }

    /**
     * Archives the company (approved decision: no hard delete). All its accounts are blocked immediately
     * by {@link AccountStatusPolicy}; data is kept and the company can be restored. Idempotent.
     */
    public void archiveCompany(Long id) {
        Company company = find(id);
        if (company.getStatus() != Company.CompanyStatus.ARCHIVED) {
            company.setStatus(Company.CompanyStatus.ARCHIVED);
            company.setArchivedAt(java.time.LocalDateTime.now());
        }
    }

    /** Restores an archived company to ACTIVE. */
    public CompanyResponse restoreCompany(Long id) {
        Company company = find(id);
        if (company.getStatus() != Company.CompanyStatus.ARCHIVED) {
            throw ApiException.conflict("Company is not archived");
        }
        company.setStatus(Company.CompanyStatus.ACTIVE);
        company.setArchivedAt(null);
        return CompanyResponse.fromEntity(company);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAdmins(Long id) {
        find(id);
        return userRepository.findByCompanyIdAndRoleOrderByFullNameAsc(id, Role.COMPANY_ADMIN).stream()
                .map(UserResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse findById(Long id) {
        return CompanyResponse.fromEntity(find(id));
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> list(int page, int size, String sortBy, String sortDir, String status) {
        if (!SORTABLE.contains(sortBy)) {
            throw ApiException.badRequest("Unsupported sort field");
        }
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        var pageable = PageRequest.of(Math.max(page, 0), UserService.clampSize(size), sort);
        // Archived companies are hidden unless explicitly requested.
        var result = (status == null || status.isBlank())
                ? companyRepository.findByStatusNot(Company.CompanyStatus.ARCHIVED, pageable)
                : companyRepository.findByStatus(parseFilter(status), pageable);
        return result.map(CompanyResponse::fromEntity).getContent();
    }

    /** Suspension (INACTIVE) blocks every account of the tenant immediately (see AccountStatusPolicy). */
    public CompanyResponse updateStatus(Long id, String status) {
        Company company = findNotArchived(id);
        company.setStatus(parseStatus(status));
        return CompanyResponse.fromEntity(company);
    }

    public CompanyResponse updateLogo(Long id, String logoUrl) {
        Company company = findNotArchived(id);
        company.setLogo(logoUrl);
        return CompanyResponse.fromEntity(company);
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> searchCompanies(String query, int page, int size) {
        return companyRepository.searchNotArchived(query == null ? "" : query.trim(),
                PageRequest.of(Math.max(page, 0), UserService.clampSize(size), Sort.by("name")))
                .map(CompanyResponse::fromEntity).getContent();
    }

    private Company find(Long id) {
        return companyRepository.findById(id).orElseThrow(() -> ApiException.notFound("Company"));
    }

    private Company findNotArchived(Long id) {
        Company company = find(id);
        if (company.getStatus() == Company.CompanyStatus.ARCHIVED) {
            throw ApiException.conflict("Company is archived; restore it first");
        }
        return company;
    }

    private static Company.CompanyStatus parseFilter(String status) {
        return switch (status.toLowerCase()) {
            case "active" -> Company.CompanyStatus.ACTIVE;
            case "inactive" -> Company.CompanyStatus.INACTIVE;
            case "archived" -> Company.CompanyStatus.ARCHIVED;
            default -> throw ApiException.badRequest("Status filter must be 'active', 'inactive' or 'archived'");
        };
    }

    private static Company.CompanyStatus parseStatus(String status) {
        return switch (status.toLowerCase()) {
            case "active" -> Company.CompanyStatus.ACTIVE;
            case "inactive" -> Company.CompanyStatus.INACTIVE;
            default -> throw ApiException.badRequest("Status must be either 'active' or 'inactive'");
        };
    }
}
