package com.samad.skillMapr_api.auth;

import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.services.AccountStatusPolicy;

import lombok.RequiredArgsConstructor;

/**
 * OAuth2 login only signs in an existing, active, provisioned account with the same email.
 * It never creates accounts (accounts must belong to a tenant; see AUDIT_REPORT.md Q2).
 */
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final AccountStatusPolicy accountStatusPolicy;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        String email = AuthService.normalizeEmail(oAuth2User.getAttribute("email"));
        boolean allowed = email != null && userRepository.findWithCompanyByEmail(email)
                .filter(accountStatusPolicy::canAuthenticate).isPresent();
        if (!allowed) {
            throw new OAuth2AuthenticationException(new OAuth2Error("account_not_found"));
        }
        return oAuth2User;
    }
}
