package com.samad.skillMapr_api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.config.JwtUtils;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.services.AccountStatusPolicy;

import lombok.RequiredArgsConstructor;

/** Individual-account authentication for every role (super admin, company admin, collaborator). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {
    private static final String BAD_CREDENTIALS = "Email ou mot de passe incorrect";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AccountStatusPolicy accountStatusPolicy;

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findWithCompanyByEmail(normalizeEmail(request.getEmail()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS));
        // Password is checked before status so account state is not disclosed to someone without it.
        if (user.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS);
        }
        if (!accountStatusPolicy.canAuthenticate(user)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Compte ou entreprise désactivé");
        }
        return tokensFor(user, "Connexion réussie");
    }

    public AuthResponse refreshToken(String refreshToken) {
        User user = jwtUtils.verify(refreshToken, JwtUtils.REFRESH)
                .flatMap(userRepository::findWithCompanyById)
                .filter(accountStatusPolicy::canAuthenticate)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Token invalide ou expiré"));
        return tokensFor(user, "Token rafraîchi");
    }

    public AuthResponse tokensFor(User user, String message) {
        return AuthResponse.builder()
                .token(jwtUtils.generateToken(user))
                .refreshToken(jwtUtils.generateRefreshToken(user))
                .user(AuthResponse.UserInfo.from(user))
                .message(message)
                .success(true)
                .build();
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
