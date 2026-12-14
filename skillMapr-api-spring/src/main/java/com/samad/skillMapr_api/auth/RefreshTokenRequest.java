package com.samad.skillMapr_api.auth;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class RefreshTokenRequest {
    @NotBlank(message = "Le token de rafraîchissement est obligatoire")
    private String refreshToken;
}