package com.samad.skillMapr_api.auth;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.samad.skillMapr_api.config.JwtUtils;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.services.AccountStatusPolicy;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final AccountStatusPolicy accountStatusPolicy;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = AuthService.normalizeEmail(oAuth2User.getAttribute("email"));
        var user = email == null ? null : userRepository.findWithCompanyByEmail(email)
                .filter(accountStatusPolicy::canAuthenticate).orElse(null);
        if (user == null) {
            response.sendRedirect(frontendUrl + "/auth/login?error=oauth2_failed");
            return;
        }
        // TODO(Phase 8 / S14): avoid putting the token in the URL.
        response.sendRedirect(frontendUrl + "/oauth2/success?token=" + jwtUtils.generateToken(user));
    }
}
