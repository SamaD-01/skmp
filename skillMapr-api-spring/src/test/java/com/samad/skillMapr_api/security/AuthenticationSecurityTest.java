package com.samad.skillMapr_api.security;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Login, token types, status enforcement and the JSON 401 contract (audit probes P2, P3, P10, P11, P12). */
class AuthenticationSecurityTest extends AbstractIntegrationTest {

    private String login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void companyAdminLogsInWithIndividualAccount() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", "ADMIN@a.test", "password", PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("COMPANY_ADMIN"))
                .andExpect(jsonPath("$.user.companyId").value(tenantA.getId().toString()))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveSame401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@a.test\",\"password\":\"nope-nope-nope\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ghost@a.test\",\"password\":\"nope-nope-nope\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sharedCompanyLoginAndPublicRegistrationNoLongerExist() throws Exception {
        mvc.perform(post("/api/auth/company/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@a.test\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().is(anyOf(is(401), is(404))));
        mvc.perform(post("/api/auth/company/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Evil\",\"email\":\"x@evil.test\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().is(anyOf(is(401), is(404))));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"E\",\"lastName\":\"V\",\"email\":\"x@evil.test\",\"password\":\"" + PASSWORD + "\",\"confirmPassword\":\"" + PASSWORD + "\"}"))
                .andExpect(status().is(anyOf(is(401), is(404))));
        org.assertj.core.api.Assertions.assertThat(companies.count()).isEqualTo(2);
    }

    @Test
    void unauthenticatedApiCallGetsJson401NotRedirect() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void garbageTokenIs401() throws Exception {
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() throws Exception {
        String refresh = jwt.generateRefreshToken(userA1);
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accessTokenCannotBeUsedAsRefreshToken() throws Exception {
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("refreshToken", token(userA1)))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("refreshToken", jwt.generateRefreshToken(userA1)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        String forged = io.jsonwebtoken.Jwts.builder().setSubject("root@platform.test")
                .claim("userId", superAdmin.getId()).claim("tokenType", "ACCESS").claim("role", "SUPER_ADMIN")
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                        "another-key-another-key-another-key-0000".getBytes()), io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();
        mvc.perform(get("/api/companies").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void suspendingTenantBlocksExistingTokensAndLogin() throws Exception {
        String tokenA1 = token(userA1);
        String tokenB1 = token(userB1);
        mvc.perform(patchAs(superAdmin, Map.of("status", "inactive"), "/api/companies/{id}/status", tenantA.getId()))
                .andExpect(status().isOk());

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + tokenA1))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", "a1@a.test", "password", PASSWORD))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("refreshToken", jwt.generateRefreshToken(userA1)))))
                .andExpect(status().isUnauthorized());
        // The other tenant is unaffected.
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + tokenB1))
                .andExpect(status().isOk());
    }

    @Test
    void deactivatedUserLosesAccessImmediately() throws Exception {
        String tokenA1 = token(userA1);
        mvc.perform(patchAs(adminA, Map.of("active", false), "/api/users/{id}/status", userA1.getId()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + tokenA1))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangesInDatabaseApplyToExistingTokens() throws Exception {
        // Token claims are not trusted for authorization: the role is reloaded on each request.
        String tokenA1 = token(userA1);
        jdbc.update("UPDATE users SET role='COMPANY_ADMIN' WHERE id=?", userA1.getId());
        mvc.perform(get("/api/projects").header("Authorization", "Bearer " + tokenA1)).andExpect(status().isOk());
        jdbc.update("UPDATE users SET role='USER' WHERE id=?", userA1.getId());
        mvc.perform(get("/api/projects").header("Authorization", "Bearer " + tokenA1)).andExpect(status().isForbidden());
    }

    @Test
    void responsesNeverContainPasswords() throws Exception {
        String body = mvc.perform(getAs(adminA, "/api/users")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(body).doesNotContain("password").doesNotContain("$2a$");
        org.assertj.core.api.Assertions.assertThat(login("a1@a.test", PASSWORD)).doesNotContain("$2a$");
    }
}
