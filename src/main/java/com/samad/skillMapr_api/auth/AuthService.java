package com.samad.skillMapr_api.auth;

import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.config.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Vérifier si l'email existe déjà
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException("Email déjà utilisé");
        }

        // Combiner firstName et lastName pour fullName
        String fullName = request.getFirstName() + " " + request.getLastName();

        var user = User.builder()
                .fullName(fullName)
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .isActive(true)
                .provider("local")
                .build();

        userRepository.save(user);

        String token = jwtUtils.generateToken(user);
        String refreshToken = jwtUtils.generateRefreshToken(user);
        
        return AuthResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .user(buildUserInfo(user))
                .message("Inscription réussie")
                .success(true)
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Email ou mot de passe incorrect"));

        if (!user.isActive()) {
            throw new AccountDisabledException("Compte désactivé");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Email ou mot de passe incorrect");
        }

        String token = jwtUtils.generateToken(user);
        String refreshToken = jwtUtils.generateRefreshToken(user);
        
        return AuthResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .user(buildUserInfo(user))
                .message("Connexion réussie")
                .success(true)
                .build();
    }

    public AuthResponse refreshToken(String token) {
        String email = jwtUtils.extractUsername(token);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Token invalide"));

        if (!jwtUtils.isTokenValid(token, user)) {
            throw new InvalidCredentialsException("Token expiré");
        }

        String newToken = jwtUtils.generateToken(user);
        String newRefreshToken = jwtUtils.generateRefreshToken(user);
        
        return AuthResponse.builder()
                .token(newToken)
                .refreshToken(newRefreshToken)
                .user(buildUserInfo(user))
                .message("Token rafraîchi")
                .success(true)
                .build();
    }
    
    private AuthResponse.UserInfo buildUserInfo(User user) {
        return AuthResponse.UserInfo.builder()
                .id(user.getId().toString())
                .email(user.getEmail())
                .name(user.getFullName())
                .role(user.getRole().name())
                .company(user.getCompany() != null ? user.getCompany().getName() : null)
                .build();
    }
}