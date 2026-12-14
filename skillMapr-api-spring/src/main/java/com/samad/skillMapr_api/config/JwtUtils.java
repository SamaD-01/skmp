package com.samad.skillMapr_api.config;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.samad.skillMapr_api.models.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

/**
 * Issues and verifies HS256 JWTs. Access and refresh tokens carry a {@code tokenType}
 * claim so one can never be used in place of the other. Role and tenant are NOT trusted
 * from the token: the filter reloads them from the database on every request.
 */
@Component
public class JwtUtils {

    public static final String ACCESS = "ACCESS";
    public static final String REFRESH = "REFRESH";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    @Value("${jwt.refresh.expiration:604800000}")
    private long refreshExpiration;

    private Key key;

    @PostConstruct
    void init() {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be set and at least 32 bytes long");
        }
        key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(User user) {
        return build(user, ACCESS, expiration)
                .claim("role", user.getRole().name())
                .claim("fullName", user.getFullName())
                .claim("companyId", user.getCompany() != null ? user.getCompany().getId() : null)
                .compact();
    }

    public String generateRefreshToken(User user) {
        return build(user, REFRESH, refreshExpiration).compact();
    }

    private io.jsonwebtoken.JwtBuilder build(User user, String type, long ttl) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("userId", user.getId())
                .claim("tokenType", type)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + ttl))
                .signWith(key, SignatureAlgorithm.HS256);
    }

    /**
     * Verifies signature, expiry and token type; returns the user id or empty if anything is wrong.
     */
    public Optional<Long> verify(String token, String expectedType) {
        try {
            Claims claims = Jwts.parserBuilder().setSigningKey(key).build()
                    .parseClaimsJws(token).getBody();
            if (!expectedType.equals(claims.get("tokenType", String.class))) {
                return Optional.empty();
            }
            Number userId = claims.get("userId", Number.class);
            return userId == null ? Optional.empty() : Optional.of(userId.longValue());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
