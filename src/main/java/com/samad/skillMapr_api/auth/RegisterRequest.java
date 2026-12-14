package com.samad.skillMapr_api.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@Schema(description = "Requête d'inscription")
@PasswordMatchValidator
public class RegisterRequest {
    @NotBlank(message = "Le prénom est obligatoire")
    @Size(min = 2, max = 50, message = "Le prénom doit contenir entre 2 et 50 caractères")
    @Schema(description = "Prénom de l'utilisateur", example = "Jean")
    private String firstName;
    
    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 50, message = "Le nom doit contenir entre 2 et 50 caractères")
    @Schema(description = "Nom de l'utilisateur", example = "Dupont")
    private String lastName;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format d'email invalide")
    @Schema(description = "Adresse email", example = "jean.dupont@example.com")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
    @Schema(description = "Mot de passe", example = "motdepasse123")
    private String password;
    
    @NotBlank(message = "La confirmation du mot de passe est obligatoire")
    @Schema(description = "Confirmation du mot de passe", example = "motdepasse123")
    private String confirmPassword;
    
    @Schema(description = "Numéro de téléphone", example = "+33123456789")
    private String phone;
    
    @Schema(description = "Acceptation des conditions", example = "true")
    private boolean acceptTerms;
}