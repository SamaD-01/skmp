package com.samad.skillMapr_api.security;

import com.samad.skillMapr_api.models.Company;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Phase 2: tenant lifecycle (archive instead of hard delete, restore, admin provisioning). */
class CompanyLifecycleTest extends AbstractIntegrationTest {

    @Test
    void archivingBlocksLoginAndExistingTokensAndRestoreReenablesThem() throws Exception {
        String oldToken = token(adminA);
        mvc.perform(deleteAs(superAdmin, "/api/companies/{id}", tenantA.getId())).andExpect(status().isNoContent());

        assertThat(login("admin@a.test")).isEqualTo("403");
        mvc.perform(post("/api/projects").header("Authorization", "Bearer " + oldToken)).andExpect(status().isUnauthorized());
        assertThat(login("admin@b.test")).isEqualTo("200");

        mvc.perform(postAs(superAdmin, Map.of(), "/api/companies/{id}/restore", tenantA.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("active"));
        assertThat(login("admin@a.test")).isEqualTo("200");
    }

    @Test
    void archivingIsIdempotentAndKeepsData() throws Exception {
        mvc.perform(deleteAs(superAdmin, "/api/companies/{id}", tenantA.getId())).andExpect(status().isNoContent());
        mvc.perform(deleteAs(superAdmin, "/api/companies/{id}", tenantA.getId())).andExpect(status().isNoContent());
        var archived = companies.findById(tenantA.getId()).orElseThrow();
        assertThat(archived.getStatus()).isEqualTo(Company.CompanyStatus.ARCHIVED);
        assertThat(archived.getArchivedAt()).isNotNull();
        assertThat(experiences.findById(expA1.getId())).isPresent();
    }

    @Test
    void archivedCompaniesAreHiddenUnlessRequested() throws Exception {
        mvc.perform(deleteAs(superAdmin, "/api/companies/{id}", tenantA.getId())).andExpect(status().isNoContent());
        mvc.perform(getAs(superAdmin, "/api/companies")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].name").value("Tenant B"));
        mvc.perform(getAs(superAdmin, "/api/companies?status=archived")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].status").value("archived"));
        mvc.perform(getAs(superAdmin, "/api/companies/search?q=tenant")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(getAs(superAdmin, "/api/companies?status=bogus")).andExpect(status().isBadRequest());
    }

    @Test
    void archivedCompanyIsReadOnlyUntilRestored() throws Exception {
        mvc.perform(deleteAs(superAdmin, "/api/companies/{id}", tenantA.getId())).andExpect(status().isNoContent());
        mvc.perform(patchAs(superAdmin, Map.of("status", "active"), "/api/companies/{id}/status", tenantA.getId()))
                .andExpect(status().isConflict());
        mvc.perform(postAs(superAdmin, Map.of("fullName", "New", "email", "new@a.test", "password", PASSWORD,
                        "role", "COMPANY_ADMIN", "companyId", tenantA.getId()), "/api/users"))
                .andExpect(status().isConflict());
        mvc.perform(postAs(superAdmin, Map.of(), "/api/companies/{id}/restore", tenantB.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void onlySuperAdminManagesLifecycle() throws Exception {
        mvc.perform(deleteAs(adminA, "/api/companies/{id}", tenantA.getId())).andExpect(status().isForbidden());
        mvc.perform(postAs(adminA, Map.of(), "/api/companies/{id}/restore", tenantA.getId())).andExpect(status().isForbidden());
        mvc.perform(getAs(userA1, "/api/companies/{id}/admins", tenantA.getId())).andExpect(status().isForbidden());
    }

    @Test
    void superAdminListsCompanyAdministrators() throws Exception {
        mvc.perform(getAs(superAdmin, "/api/companies/{id}/admins", tenantA.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("admin@a.test"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
        mvc.perform(getAs(superAdmin, "/api/companies/{id}/admins", 99999)).andExpect(status().isNotFound());
    }

    @Test
    void superAdminCanAddASecondCompanyAdministrator() throws Exception {
        mvc.perform(postAs(superAdmin, Map.of("fullName", "Second Admin", "email", "admin2@a.test", "password", PASSWORD,
                        "role", "COMPANY_ADMIN", "companyId", tenantA.getId()), "/api/users"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("COMPANY_ADMIN"));
        mvc.perform(getAs(superAdmin, "/api/companies/{id}/admins", tenantA.getId())).andExpect(jsonPath("$.length()").value(2));
    }
}
