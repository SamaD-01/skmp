package com.samad.skillMapr_api.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import com.samad.skillMapr_api.auth.CustomOAuth2UserService;
import com.samad.skillMapr_api.auth.OAuth2FailureHandler;
import com.samad.skillMapr_api.auth.OAuth2SuccessHandler;
import com.samad.skillMapr_api.security.JsonAuthHandlers;

import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JsonAuthHandlers jsonAuthHandlers;
    private final CorsConfigurationSource corsConfigurationSource;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrations;
    private final ObjectProvider<CustomOAuth2UserService> oAuth2UserService;
    private final ObjectProvider<OAuth2SuccessHandler> oAuth2SuccessHandler;
    private final ObjectProvider<OAuth2FailureHandler> oAuth2FailureHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            // Stateless bearer-token API: no cookies are used for auth, so CSRF does not apply.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/refresh").permitAll()
                .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/").permitAll()
                // Coarse role gates (first layer, evaluated before request bodies are parsed/validated).
                // Fine-grained and tenant rules are enforced again by @PreAuthorize and in the services.
                .requestMatchers("/api/companies/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/projects/**").hasRole("COMPANY_ADMIN")
                .requestMatchers("/api/experiences/**").hasAnyRole("COMPANY_ADMIN", "USER")
                .requestMatchers("/api/learning-paths/**").hasRole("COMPANY_ADMIN")
                .requestMatchers("/api/me/**").hasRole("USER")
                .requestMatchers("/api/dashboard/platform").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/dashboard/company").hasRole("COMPANY_ADMIN")
                .requestMatchers("/api/dashboard/me").hasRole("USER")
                .requestMatchers(HttpMethod.POST, "/api/skills/**", "/api/files/**").hasRole("SUPER_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/skills/**", "/api/files/**").hasRole("SUPER_ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/users/**").hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/users/**").hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/users/**").hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/users/**").hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint(jsonAuthHandlers)
                .accessDeniedHandler(jsonAuthHandlers))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        // OAuth2 login only when providers are configured (profile "oauth").
        if (clientRegistrations.getIfAvailable() != null) {
            http.oauth2Login(oauth2 -> oauth2
                .userInfoEndpoint(u -> u.userService(oAuth2UserService.getObject()))
                .successHandler(oAuth2SuccessHandler.getObject())
                .failureHandler(oAuth2FailureHandler.getObject()));
        }
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
