package com.samad.skillMapr_api.auth;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.samad.skillMapr_api.config.JwtUtils;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.UserRepository;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {

        try {
            OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
            String email = oAuth2User.getAttribute("email");

            if (email == null) {
                log.error("Email non trouvé dans les attributs OAuth2");
                response.sendRedirect("http://localhost:4200/login?error=oauth2_failed");
                return;
            }

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Utilisateur OAuth2 non trouvé"));

            String token = jwtUtils.generateToken(user);

            // Rediriger vers le frontend avec le token
            String redirectUrl = String.format("http://localhost:4200/oauth2/success?token=%s", token);
            response.sendRedirect(redirectUrl);

            log.info("Authentification OAuth2 réussie pour l'utilisateur: {}", email);

        } catch (Exception e) {
            log.error("Erreur lors de l'authentification OAuth2", e);
            response.sendRedirect("http://localhost:4200/login?error=oauth2_failed");
        }
    }
}
