package com.samad.skillMapr_api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Role;

/** Account management, privilege escalation and platform-level operations (audit probes P4, P5, P16). */
class UserAndCompanyAuthorizationTest extends AbstractIntegrationTest {

    private Map<String, Object> newUser(String email, String role) {
        Map<String, Object> m = new HashMap<>(Map.of("fullName", "New Person", "email", email, "password", PASSWORD));
        if (role != null) m.put("role", role);
        return m;
    }

    // ---------- P16 regression: role escalation through update ----------
    @Test
    void companyAdminCannotEscalateRoleThroughUpdate() throws Exception {
        String tokenA1 = token(userA1);
        Map<String, Object> body = Map.of("fullName", "User A1", "email", "a1@a.test",
                "role", "SUPER_ADMIN", "companyId", tenantB.getId(), "password", "x", "active", false);
        mvc.perform(putAs(adminA, body, "/api/users/{id}", userA1.getId())).andExpect(status().isOk());

        var reloaded = users.findWithCompanyById(userA1.getId()).orElseThrow();
        assertThat(reloaded.getRole()).isEqualTo(Role.USER);
        assertThat(reloaded.getCompany().getId()).isEqualTo(tenantA.getId());
        assertThat(reloaded.isActive()).isTrue();
        assertThat(encoder.matches(PASSWORD, reloaded.getPassword())).isTrue();
        mvc.perform(get("/api/companies", tokenA1)).andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder get(String url, String token) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                .header("Authorization", "Bearer " + token);
    }

    // ---------- P5 regression: role escalation through create ----------
    @Test
    void companyAdminCannotCreateAdmins() throws Exception {
        mvc.perform(postAs(adminA, newUser("evil@a.test", "SUPER_ADMIN"), "/api/users")).andExpect(status().isForbidden());
        mvc.perform(postAs(adminA, newUser("evil2@a.test", "COMPANY_ADMIN"), "/api/users")).andExpect(status().isForbidden());
        assertThat(users.findByEmail("evil@a.test")).isEmpty();
        assertThat(users.findByEmail("evil2@a.test")).isEmpty();
    }

    @Test
    void companyAdminCannotCreateUserInAnotherTenant() throws Exception {
        Map<String, Object> body = newUser("x@b.test", null);
        body.put("companyId", tenantB.getId());
        mvc.perform(postAs(adminA, body, "/api/users")).andExpect(status().isForbidden());
    }

    @Test
    void companyAdminCreatesCollaboratorWithHashedPasswordWhoCanLogIn() throws Exception {
        mvc.perform(postAs(adminA, newUser("New@A.test", null), "/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.companyId").value(tenantA.getId()))
                .andExpect(jsonPath("$.email").value("new@a.test"))
                .andExpect(jsonPath("$.password").doesNotExist());
        assertThat(users.findByEmail("new@a.test").orElseThrow().getPassword()).startsWith("$2");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", "new@a.test", "password", PASSWORD))))
                .andExpect(status().isOk());
    }

    @Test
    void duplicateEmailIsConflict() throws Exception {
        mvc.perform(postAs(adminA, newUser("b1@b.test", null), "/api/users")).andExpect(status().isConflict());
    }

    @Test
    void invalidUserPayloadIs400() throws Exception {
        mvc.perform(postAs(adminA, Map.of("email", "not-an-email"), "/api/users"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    // ---------- Cross-tenant IDOR on users ----------
    @Test
    void companyAdminCannotReadUpdateOrDeleteOtherTenantUsers() throws Exception {
        mvc.perform(getAs(adminA, "/api/users/{id}", userB1.getId())).andExpect(status().isNotFound());
        mvc.perform(putAs(adminA, Map.of("fullName", "Hacked", "email", "b1@b.test"), "/api/users/{id}", userB1.getId()))
                .andExpect(status().isNotFound());
        mvc.perform(patchAs(adminA, Map.of("password", "Another-Pass-1"), "/api/users/{id}/password", userB1.getId()))
                .andExpect(status().isNotFound());
        mvc.perform(deleteAs(adminA, "/api/users/{id}", userB1.getId())).andExpect(status().isNotFound());
        assertThat(users.findById(userB1.getId()).orElseThrow().getFullName()).isEqualTo("User B1");
    }

    @Test
    void companyAdminListsOnlyOwnTenant() throws Exception {
        mvc.perform(getAs(adminA, "/api/users").param("companyId", tenantB.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].companyId").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is(tenantA.getId().intValue()))))
                .andExpect(jsonPath("$.length()").value(3));
        mvc.perform(getAs(adminA, "/api/users/company").param("search", "b1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void companyAdminCannotManageAnotherAdminOrThemselvesDestructively() throws Exception {
        var adminA2 = user("Admin A2", "admin2@a.test", Role.COMPANY_ADMIN, tenantA);
        mvc.perform(deleteAs(adminA, "/api/users/{id}", adminA2.getId())).andExpect(status().isForbidden());
        mvc.perform(deleteAs(adminA, "/api/users/{id}", adminA.getId())).andExpect(status().isBadRequest());
        mvc.perform(patchAs(adminA, Map.of("active", false), "/api/users/{id}/status", adminA.getId()))
                .andExpect(status().isBadRequest());
    }

    // ---------- Collaborator restrictions ----------
    @Test
    void collaboratorSeesOnlySelfAndCannotAdminister() throws Exception {
        mvc.perform(getAs(userA1, "/api/users/me")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userA1.getId()));
        mvc.perform(getAs(userA1, "/api/users/{id}", userA1.getId())).andExpect(status().isOk());
        mvc.perform(getAs(userA1, "/api/users/{id}", userA2.getId())).andExpect(status().isNotFound());
        mvc.perform(getAs(userA1, "/api/users")).andExpect(status().isForbidden());
        mvc.perform(postAs(userA1, newUser("c@a.test", null), "/api/users")).andExpect(status().isForbidden());
        mvc.perform(putAs(userA1, Map.of("fullName", "Me", "email", "a1@a.test", "role", "SUPER_ADMIN"),
                "/api/users/{id}", userA1.getId())).andExpect(status().isForbidden());
        mvc.perform(deleteAs(userA1, "/api/users/{id}", userA2.getId())).andExpect(status().isForbidden());
    }

    // ---------- Platform operations ----------
    @Test
    void onlySuperAdminManagesCompanies() throws Exception {
        for (var u : new com.samad.skillMapr_api.models.User[] {adminA, userA1}) {
            mvc.perform(getAs(u, "/api/companies")).andExpect(status().isForbidden());
            mvc.perform(getAs(u, "/api/companies/{id}", tenantA.getId())).andExpect(status().isForbidden());
            mvc.perform(patchAs(u, Map.of("status", "inactive"), "/api/companies/{id}/status", tenantB.getId()))
                    .andExpect(status().isForbidden());
            mvc.perform(deleteAs(u, "/api/companies/{id}", tenantB.getId())).andExpect(status().isForbidden());
        }
        mvc.perform(getAs(superAdmin, "/api/companies")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].loginEmail").doesNotExist());
        assertThat(companies.findById(tenantB.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void superAdminCreatesTenantWithIndividualAdminAtomically() throws Exception {
        Map<String, Object> body = Map.of("name", "Tenant C", "email", "contact@c.test",
                "adminFullName", "Admin C", "adminEmail", "admin@c.test", "adminPassword", PASSWORD);
        mvc.perform(postAs(superAdmin, body, "/api/companies")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("active"));
        var admin = users.findWithCompanyByEmail("admin@c.test").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.COMPANY_ADMIN);
        assertThat(admin.getCompany().getName()).isEqualTo("Tenant C");

        // Duplicate admin email: rejected and no orphan company left behind.
        Map<String, Object> dup = Map.of("name", "Tenant D", "email", "contact@d.test",
                "adminFullName", "Admin D", "adminEmail", "admin@a.test", "adminPassword", PASSWORD);
        mvc.perform(postAs(superAdmin, dup, "/api/companies")).andExpect(status().isConflict());
        assertThat(companies.count()).isEqualTo(3);
    }

    @Test
    void superAdminCanCreateCompanyAdminButNotTenantlessCollaborator() throws Exception {
        Map<String, Object> ok = newUser("admin3@a.test", "COMPANY_ADMIN");
        ok.put("companyId", tenantA.getId());
        mvc.perform(postAs(superAdmin, ok, "/api/users")).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("COMPANY_ADMIN"));
        mvc.perform(postAs(superAdmin, newUser("orphan@x.test", "USER"), "/api/users")).andExpect(status().isBadRequest());
    }

    @Test
    void sortParameterIsWhitelisted() throws Exception {
        mvc.perform(getAs(superAdmin, "/api/companies").param("sortBy", "password")).andExpect(status().isBadRequest());
    }

    @Test
    void deletingCompanyArchivesItAndKeepsItsData() throws Exception {
        mvc.perform(deleteAs(superAdmin, "/api/companies/{id}", tenantA.getId())).andExpect(status().isNoContent());
        assertThat(users.findById(userA1.getId())).isPresent();
        assertThat(projects.findById(projectA.getId())).isPresent();
        assertThat(companies.findById(tenantA.getId()).orElseThrow().getStatus()).isEqualTo(Company.CompanyStatus.ARCHIVED);
        assertThat(companies.findById(tenantB.getId()).orElseThrow().getStatus()).isEqualTo(Company.CompanyStatus.ACTIVE);
    }
}
