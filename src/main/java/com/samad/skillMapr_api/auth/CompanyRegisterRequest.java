package com.samad.skillMapr_api.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Requête d'inscription d'entreprise")
public class CompanyRegisterRequest {
    @NotBlank(message = "Le nom de l'entreprise est obligatoire")
    @Schema(description = "Nom de l'entreprise", example = "TechCorp Inc.")
    private String name;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format d'email invalide")
    @Schema(description = "Email de l'entreprise", example = "contact@techcorp.com")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 6, message = "Le mot de passe doit contenir au moins 6 caractères")
    @Schema(description = "Mot de passe", example = "password123")
    private String password;

    @Schema(description = "Personne de contact", example = "Jean Dupont")
    private String contactPerson;
}
