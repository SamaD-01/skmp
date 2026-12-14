package com.samad.skillMapr_api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// import com.samad.skillMapr_api.auth.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth/company")
@RequiredArgsConstructor
@Tag(name = "Company Authentication", description = "API d'authentification pour les entreprises")
public class CompanyAuthController {

    private final CompanyAuthService companyAuthService;

    @PostMapping("/register")
    @Operation(
        summary = "Inscription d'une nouvelle entreprise",
        description = "Permet à une entreprise de créer un compte avec les privilèges COMPANY_ADMIN"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Entreprise inscrite avec succès",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AuthResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Données d'inscription invalides",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Email d'entreprise déjà utilisé",
            content = @Content
        )
    })
    public ResponseEntity<AuthResponse> registerCompany(
        @Parameter(description = "Données d'inscription de l'entreprise", required = true)
        @Valid @RequestBody CompanyRegisterRequest request
    ) {
        try {
            return ResponseEntity.ok(companyAuthService.registerCompany(request));
        } catch (EmailAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(AuthResponse.builder()
                            .token(null)
                            .message("Email d'entreprise déjà utilisé")
                            .success(false)
                            .build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(AuthResponse.builder()
                            .token(null)
                            .message("Erreur lors de l'inscription de l'entreprise")
                            .success(false)
                            .build());
        }
    }

    @PostMapping("/login")
    @Operation(
        summary = "Connexion d'une entreprise",
        description = "Authentifie une entreprise et retourne un token JWT avec le rôle COMPANY_ADMIN"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Connexion d'entreprise réussie",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AuthResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Email ou mot de passe incorrect",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Compte entreprise désactivé",
            content = @Content
        )
    })
    public ResponseEntity<AuthResponse> loginCompany(
        @Parameter(description = "Identifiants de connexion de l'entreprise", required = true)
        @Valid @RequestBody CompanyLoginRequest request
    ) {
        try {
            return ResponseEntity.ok(companyAuthService.loginCompany(request));
        } catch (InvalidCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(AuthResponse.builder()
                            .token(null)
                            .message("Email ou mot de passe incorrect")
                            .success(false)
                            .build());
        } catch (AccountDisabledException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(AuthResponse.builder()
                            .token(null)
                            .message("Compte entreprise désactivé")
                            .success(false)
                            .build());
        }
    }

    @PostMapping("/refresh")
    @Operation(
        summary = "Rafraîchir le token d'entreprise",
        description = "Génère un nouveau token JWT pour une entreprise à partir d'un token valide"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Token rafraîchi avec succès",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = AuthResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Token invalide ou expiré",
            content = @Content
        )
    })
    public ResponseEntity<AuthResponse> refreshCompanyToken(HttpServletRequest request) {
        try {
            String token = extractTokenFromRequest(request);
            return ResponseEntity.ok(companyAuthService.refreshCompanyToken(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(AuthResponse.builder()
                            .token(null)
                            .message("Token d'entreprise invalide")
                            .success(false)
                            .build());
        }
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        throw new IllegalArgumentException("Token manquant");
    }
}