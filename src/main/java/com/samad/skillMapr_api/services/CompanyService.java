package com.samad.skillMapr_api.services;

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
        Company company = find(id);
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

    /** Hard delete (existing behaviour, cascades to the tenant's users and projects). Pending decision Q4. */
    public void deleteCompany(Long id) {
        companyRepository.delete(find(id));
    }

    @Transactional(readOnly = true)
    public CompanyResponse findById(Long id) {
        return CompanyResponse.fromEntity(find(id));
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> list(int page, int size, String sortBy, String sortDir) {
        if (!SORTABLE.contains(sortBy)) {
            throw ApiException.badRequest("Unsupported sort field");
        }
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        return companyRepository.findAll(PageRequest.of(Math.max(page, 0), UserService.clampSize(size), sort))
                .map(CompanyResponse::fromEntity).getContent();
    }

    /** Suspension (INACTIVE) blocks every account of the tenant immediately (see AccountStatusPolicy). */
    public CompanyResponse updateStatus(Long id, String status) {
        Company company = find(id);
        company.setStatus(parseStatus(status));
        return CompanyResponse.fromEntity(company);
    }

    public CompanyResponse updateLogo(Long id, String logoUrl) {
        Company company = find(id);
        company.setLogo(logoUrl);
        return CompanyResponse.fromEntity(company);
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> searchCompanies(String query, int page, int size) {
        return companyRepository.search(query == null ? "" : query.trim(),
                PageRequest.of(Math.max(page, 0), UserService.clampSize(size), Sort.by("name")))
                .map(CompanyResponse::fromEntity).getContent();
    }

    private Company find(Long id) {
        return companyRepository.findById(id).orElseThrow(() -> ApiException.notFound("Company"));
    }

    private static Company.CompanyStatus parseStatus(String status) {
        return switch (status.toLowerCase()) {
            case "active" -> Company.CompanyStatus.ACTIVE;
            case "inactive" -> Company.CompanyStatus.INACTIVE;
            default -> throw ApiException.badRequest("Status must be either 'active' or 'inactive'");
        };
    }
}
