package com.samad.skillMapr_api.security;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Phase 7: each dashboard is role-restricted and shows only data the caller may see. */
class DashboardTest extends AbstractIntegrationTest {

    @Test
    void platformDashboardIsSuperAdminOnly() throws Exception {
        mvc.perform(getAs(superAdmin, "/api/dashboard/platform")).andExpect(status().isOk())
                .andExpect(jsonPath("$.activeCompanies").value(2))
                .andExpect(jsonPath("$.companyAdmins").value(2))
                .andExpect(jsonPath("$.collaborators").value(3))
                .andExpect(jsonPath("$.catalogueSkills").value(2));
        mvc.perform(getAs(adminA, "/api/dashboard/platform")).andExpect(status().isForbidden());
        mvc.perform(getAs(userA1, "/api/dashboard/platform")).andExpect(status().isForbidden());
    }

    @Test
    void companyDashboardCountsOnlyOwnCompany() throws Exception {
        mvc.perform(postAs(adminA, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isOk());
        mvc.perform(postAs(userA2, Map.of(), "/api/me/projects/{id}/requests", projectA.getId())).andExpect(status().isOk());
        mvc.perform(getAs(adminA, "/api/dashboard/company")).andExpect(status().isOk())
                .andExpect(jsonPath("$.collaborators").value(2))
                .andExpect(jsonPath("$.pendingSkillReviews").value(0))
                .andExpect(jsonPath("$.approvedSkills").value(1))
                .andExpect(jsonPath("$.pendingProjectRequests").value(1))
                .andExpect(jsonPath("$.openProjects").value(1))
                .andExpect(jsonPath("$.topApprovedSkills[0].name").value("Java"));
        mvc.perform(getAs(adminB, "/api/dashboard/company"))
                .andExpect(jsonPath("$.collaborators").value(1))
                .andExpect(jsonPath("$.pendingSkillReviews").value(1))
                .andExpect(jsonPath("$.pendingProjectRequests").value(0))
                .andExpect(jsonPath("$.topApprovedSkills.length()").value(0));
        mvc.perform(getAs(userA1, "/api/dashboard/company")).andExpect(status().isForbidden());
        mvc.perform(getAs(superAdmin, "/api/dashboard/company")).andExpect(status().isForbidden());
    }

    @Test
    void personalDashboardShowsOnlyOwnData() throws Exception {
        mvc.perform(getAs(userA1, "/api/dashboard/me")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingSkills").value(1))
                .andExpect(jsonPath("$.assignedProjects").value(0));
        mvc.perform(getAs(userA2, "/api/dashboard/me")).andExpect(jsonPath("$.pendingSkills").value(0));
        mvc.perform(getAs(adminA, "/api/dashboard/me")).andExpect(status().isForbidden());
    }
}
