package com.samad.skillMapr_api.config;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.security.AuthUser;
import com.samad.skillMapr_api.services.AccountStatusPolicy;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Authenticates requests carrying a Bearer ACCESS token. The user is reloaded on every request so
 * role changes, deactivation and tenant suspension take effect immediately. Any invalid token
 * leaves the request unauthenticated (the entry point then answers 401).
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final AccountStatusPolicy accountStatusPolicy;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwtUtils.verify(header.substring(7), JwtUtils.ACCESS)
                    .flatMap(userRepository::findWithCompanyById)
                    .filter(accountStatusPolicy::canAuthenticate)
                    .ifPresent(user -> {
                        AuthUser principal = AuthUser.from(user);
                        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.authorities());
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
        }
        filterChain.doFilter(request, response);
    }
}
