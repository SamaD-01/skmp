package com.samad.skillMapr_api.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Réponse d'authentification")
public class AuthResponse {
    @Schema(description = "Token JWT", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String token;
    
    @Schema(description = "Message de statut", example = "Connexion réussie")
    private String message;
    
    @Schema(description = "Succès de l'opération", example = "true")
    private boolean success;
    
    @Schema(description = "Informations utilisateur")
    private UserInfo user;
    
    @Schema(description = "Token de rafraîchissement")
    private String refreshToken;

    public AuthResponse(String token) {
        this.token = token;
        this.message = "Succès";
        this.success = true;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UserInfo {
        private String id;
        private String email;
        private String name;
        private String role;
        private String company;
        private String avatar;
        private String domain; // Pour corp users
    }
}