package com.samad.skillMapr_api.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.config.JwtUtils;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.repositories.CompanyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CompanyAuthService {
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Transactional
    public AuthResponse registerCompany(CompanyRegisterRequest request) {
        // Vérifier si l'email de connexion existe déjà
        if (companyRepository.existsByLoginEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email d'entreprise déjà utilisé");
        }

        var company = Company.builder()
                .name(request.getName())
                .email(request.getEmail()) // Contact email
                .loginEmail(request.getEmail()) // Login email (same as contact for registration)
                .password(passwordEncoder.encode(request.getPassword()))
                .contactPerson(request.getContactPerson())
                .isActive(true)
                .build();

        companyRepository.save(company);

        String token = jwtUtils.generateCompanyToken(company);
        String refreshToken = jwtUtils.generateCompanyRefreshToken(company);
        
        return AuthResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .user(buildCompanyUserInfo(company))
                .message("Inscription d'entreprise réussie")
                .success(true)
                .build();
    }

    public AuthResponse loginCompany(CompanyLoginRequest request) {
        var company = companyRepository.findByLoginEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Email ou mot de passe incorrect"));

        if (!company.isActive()) {
            throw new AccountDisabledException("Compte entreprise désactivé");
        }

        if (!passwordEncoder.matches(request.getPassword(), company.getPassword())) {
            throw new InvalidCredentialsException("Email ou mot de passe incorrect");
        }

        String token = jwtUtils.generateCompanyToken(company);
        String refreshToken = jwtUtils.generateCompanyRefreshToken(company);
        
        return AuthResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .user(buildCompanyUserInfo(company))
                .message("Connexion d'entreprise réussie")
                .success(true)
                .build();
    }

    public AuthResponse refreshCompanyToken(String token) {
        String email = jwtUtils.extractUsername(token);
        Company company = companyRepository.findByLoginEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Token invalide"));

        if (!jwtUtils.isTokenValid(token, company)) {
            throw new InvalidCredentialsException("Token expiré");
        }

        String newToken = jwtUtils.generateCompanyToken(company);
        String newRefreshToken = jwtUtils.generateCompanyRefreshToken(company);
        
        return AuthResponse.builder()
                .token(newToken)
                .refreshToken(newRefreshToken)
                .user(buildCompanyUserInfo(company))
                .message("Token d'entreprise rafraîchi")
                .success(true)
                .build();
    }
    
    private AuthResponse.UserInfo buildCompanyUserInfo(Company company) {
        return AuthResponse.UserInfo.builder()
                .id(company.getId().toString())
                .email(company.getEmail())
                .name(company.getName())
                .role("COMPANY_ADMIN")
                .company(company.getName())
                .domain(extractDomainFromEmail(company.getEmail()))
                .build();
    }
    
    private String extractDomainFromEmail(String email) {
        return email.substring(email.indexOf("@") + 1);
    }
}