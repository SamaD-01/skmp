package com.samad.skillMapr_api.controllers.api;

import java.time.LocalDateTime;
import java.util.List;
// import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
// import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.dto.Company.CompanyCreateRequest;
import com.samad.skillMapr_api.dto.Company.CompanyResponse;
import com.samad.skillMapr_api.dto.Company.CompanyUpdateRequest;
import com.samad.skillMapr_api.dto.Company.PasswordResetRequest;
import com.samad.skillMapr_api.dto.Company.StatusUpdateRequest;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.services.CompanyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
// import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Company Management", description = "API pour la gestion des entreprises")
@SecurityRequirement(name = "Bearer Authentication")
public class CompanyController {

    private final CompanyService companyService;
    private final CompanyRepository companyRepository;
    // private final PasswordEncoder passwordEncoder;

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(
        summary = "Créer une nouvelle entreprise",
        description = "Permet de créer une nouvelle entreprise dans le système. Réservé aux SUPER_ADMIN."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Entreprise créée avec succès",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CompanyResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Données d'entrée invalides",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Entreprise avec cet email existe déjà",
            content = @Content
        )
    })
    public ResponseEntity<CompanyResponse> createCompany(
        @Parameter(description = "Données de l'entreprise à créer", required = true)
        @Valid @RequestBody CompanyCreateRequest request
    ) {
        Company company = companyService.createCompany(request);
        return ResponseEntity.ok(CompanyResponse.fromEntity(company));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(
        summary = "Modifier une entreprise",
        description = "Met à jour les informations d'une entreprise existante. Réservé aux SUPER_ADMIN."
    )
    public ResponseEntity<CompanyResponse> updateCompany(
        @Parameter(description = "ID de l'entreprise à modifier", required = true)
        @PathVariable Long id,
        @Parameter(description = "Nouvelles données de l'entreprise", required = true)
        @Valid @RequestBody CompanyUpdateRequest request
    ) {
        Company company = companyService.updateCompany(id, request);
        return ResponseEntity.ok(CompanyResponse.fromEntity(company));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(
        summary = "Supprimer une entreprise",
        description = "Supprime définitivement une entreprise du système. Réservé aux SUPER_ADMIN."
    )
    public ResponseEntity<Void> deleteCompany(
        @Parameter(description = "ID de l'entreprise à supprimer", required = true)
        @PathVariable Long id
    ) {
        companyService.deleteCompany(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(
        summary = "Récupérer toutes les entreprises",
        description = "Retourne la liste complète de toutes les entreprises enregistrées dans le système avec pagination."
    )
    @CrossOrigin(origins = "http://localhost:4200")
    public ResponseEntity<List<CompanyResponse>> getAllCompanies(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "name") String sortBy,
        @RequestParam(defaultValue = "asc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
            Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Company> companies = companyRepository.findAll(pageable);
        
        List<CompanyResponse> response = companies.getContent().stream()
            .map(CompanyResponse::fromEntity)
            .toList();
            
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Récupérer une entreprise par ID")
    public ResponseEntity<CompanyResponse> getCompanyById(@PathVariable Long id) {
        Company company = companyService.findById(id);
        return ResponseEntity.ok(CompanyResponse.fromEntity(company));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Mettre à jour le statut d'une entreprise")
    public ResponseEntity<CompanyResponse> updateCompanyStatus(
        @PathVariable Long id,
        @Valid @RequestBody StatusUpdateRequest request
    ) {
        Company company = companyService.updateStatus(id, request.getStatus());
        return ResponseEntity.ok(CompanyResponse.fromEntity(company));
    }

    @PatchMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Réinitialiser le mot de passe d'une entreprise")
    public ResponseEntity<Void> resetCompanyPassword(
        @PathVariable Long id,
        @Valid @RequestBody PasswordResetRequest request
    ) {
        companyService.resetPassword(id, request.getPassword());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Rechercher des entreprises")
    public ResponseEntity<List<CompanyResponse>> searchCompanies(
        @RequestParam String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        List<Company> companies = companyService.searchCompanies(q, pageable);
        
        List<CompanyResponse> response = companies.stream()
            .map(CompanyResponse::fromEntity)
            .toList();
            
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/logo")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Update company logo")
    public ResponseEntity<Company> updateCompanyLogo(
            @PathVariable Long id,
            @RequestParam("logoUrl") String logoUrl
    ) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Company not found"));

        company.setLogo(logoUrl);
        company.setUpdatedAt(LocalDateTime.now());
        companyRepository.save(company);

        return ResponseEntity.ok(company);
    }

}