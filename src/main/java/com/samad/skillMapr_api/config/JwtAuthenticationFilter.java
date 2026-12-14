package com.samad.skillMapr_api.config;

import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (path.startsWith("/api/auth")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String token = authHeader.substring(7);
        final String email = jwtUtils.extractUsername(token);
        final String userType = jwtUtils.extractUserType(token);

        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = null;
            
            // Déterminer le type d'utilisateur et charger les bonnes données
            if ("COMPANY".equals(userType)) {
                Company company = companyRepository.findByEmail(email).orElse(null);
                if (company != null && jwtUtils.isTokenValid(token, company)) {
                    userDetails = company;
                    logger.info("Authentication context set for company: {}", company.getEmail());
                }
            } else {
                // Par défaut, traiter comme un utilisateur normal
                User user = userRepository.findByEmail(email).orElse(null);
                if (user != null && jwtUtils.isTokenValid(token, user)) {
                    userDetails = user;
                    logger.info("Authentication context set for user: {}", user.getEmail());
                }
            }

            if (userDetails != null) {
                var authToken = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }
}