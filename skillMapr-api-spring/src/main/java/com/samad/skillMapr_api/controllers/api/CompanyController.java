package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.dto.User.UserResponse;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.dto.Company.CompanyCreateRequest;
import com.samad.skillMapr_api.dto.Company.CompanyResponse;
import com.samad.skillMapr_api.dto.Company.CompanyUpdateRequest;
import com.samad.skillMapr_api.dto.Company.StatusUpdateRequest;
import com.samad.skillMapr_api.services.CompanyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Platform tenant management. Every operation requires SUPER_ADMIN. */
@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Companies", description = "Tenant management (Super Admin)")
public class CompanyController {

    private final CompanyService companyService;

    @PostMapping
    @Operation(summary = "Create a company and its first Company Administrator account")
    public ResponseEntity<CompanyResponse> createCompany(@Valid @RequestBody CompanyCreateRequest request) {
        return ResponseEntity.ok(companyService.createCompany(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanyResponse> updateCompany(@PathVariable Long id,
                                                         @Valid @RequestBody CompanyUpdateRequest request) {
        return ResponseEntity.ok(companyService.updateCompany(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Archive a company (data kept, all its accounts blocked, restorable)")
    public ResponseEntity<Void> archiveCompany(@PathVariable Long id) {
        companyService.archiveCompany(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore an archived company to active")
    public ResponseEntity<CompanyResponse> restoreCompany(@PathVariable Long id) {
        return ResponseEntity.ok(companyService.restoreCompany(id));
    }

    @GetMapping("/{id}/admins")
    @Operation(summary = "List the company's administrator accounts")
    public ResponseEntity<List<UserResponse>> listAdmins(@PathVariable Long id) {
        return ResponseEntity.ok(companyService.listAdmins(id));
    }

    @GetMapping
    public ResponseEntity<List<CompanyResponse>> getAllCompanies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(companyService.list(page, size, sortBy, sortDir, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyResponse> getCompanyById(@PathVariable Long id) {
        return ResponseEntity.ok(companyService.findById(id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or suspend a company (suspension blocks all its accounts immediately)")
    public ResponseEntity<CompanyResponse> updateCompanyStatus(@PathVariable Long id,
                                                               @Valid @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(companyService.updateStatus(id, request.getStatus()));
    }

    @GetMapping("/search")
    public ResponseEntity<List<CompanyResponse>> searchCompanies(@RequestParam String q,
                                                                 @RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(companyService.searchCompanies(q, page, size));
    }

    @PutMapping("/{id}/logo")
    public ResponseEntity<CompanyResponse> updateCompanyLogo(@PathVariable Long id, @RequestParam("logoUrl") String logoUrl) {
        return ResponseEntity.ok(companyService.updateLogo(id, logoUrl));
    }
}
