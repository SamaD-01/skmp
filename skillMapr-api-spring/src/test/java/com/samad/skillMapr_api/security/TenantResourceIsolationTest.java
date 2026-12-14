package com.samad.skillMapr_api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Projects, experiences and the skill catalogue across two tenants (audit probes P7, P9, P13, P14). */
class TenantResourceIsolationTest extends AbstractIntegrationTest {

    // ---------- Projects ----------
    @Test
    void projectsAreScopedToTheCallersCompany() throws Exception {
        mvc.perform(getAs(adminA, "/api/projects")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Project A"));
        mvc.perform(getAs(adminA, "/api/projects/{id}", projectB.getId())).andExpect(status().isNotFound());
        mvc.perform(putAs(adminA, Map.of("name", "Hijacked"), "/api/projects/{id}", projectB.getId()))
                .andExpect(status().isNotFound());
        mvc.perform(deleteAs(adminA, "/api/projects/{id}", projectB.getId())).andExpect(status().isNotFound());
        mvc.perform(as(adminA, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/projects/{id}/skills/{s}", projectB.getId(), javaSkill.getId())))
                .andExpect(status().isNotFound());
        assertThat(projects.findById(projectB.getId()).orElseThrow().getName()).isEqualTo("Project B");
    }

    @Test
    void createdProjectBelongsToCallersCompanyRegardlessOfPayload() throws Exception {
        Map<String, Object> body = Map.of("name", "New", "companyId", tenantB.getId(), "requiredSkillIds", List.of(javaSkill.getId()));
        mvc.perform(postAs(adminA, body, "/api/projects")).andExpect(status().isOk())
                .andExpect(jsonPath("$.companyId").value(tenantA.getId()))
                .andExpect(jsonPath("$.requiredSkills[0].name").value("Java"));
    }

    @Test
    void unknownRequiredSkillIs400() throws Exception {
        mvc.perform(postAs(adminA, Map.of("name", "New", "requiredSkillIds", List.of(999999)), "/api/projects"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void collaboratorsAndSuperAdminCannotManageProjects() throws Exception {
        mvc.perform(getAs(userA1, "/api/projects")).andExpect(status().isForbidden());
        mvc.perform(postAs(userA1, Map.of("name", "X"), "/api/projects")).andExpect(status().isForbidden());
        mvc.perform(getAs(superAdmin, "/api/projects")).andExpect(status().isForbidden());
    }

    // ---------- Experiences (P7) ----------
    @Test
    void collaboratorSeesOnlyOwnExperiences() throws Exception {
        mvc.perform(getAs(userA2, "/api/experiences")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(getAs(userA1, "/api/experiences")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(userA1.getId()));
        mvc.perform(getAs(userA2, "/api/experiences/{id}", expA1.getId())).andExpect(status().isNotFound());
        mvc.perform(getAs(userA2, "/api/experiences/user/{id}", userA1.getId())).andExpect(status().isNotFound());
        mvc.perform(getAs(userA1, "/api/experiences/{id}", expB1.getId())).andExpect(status().isNotFound());
    }

    @Test
    void experienceOwnerIsAlwaysTheCaller() throws Exception {
        Map<String, Object> body = Map.of("skillId", sqlSkill.getId(), "yearsOfExperience", 1, "level", "BEGINNER",
                "user", Map.of("id", userB1.getId()), "userId", userB1.getId());
        mvc.perform(postAs(userA1, body, "/api/experiences")).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userA1.getId()));
        assertThat(experiences.findByUserIdOrderBySkillNameAsc(userB1.getId())).hasSize(1);
    }

    @Test
    void onlyOwnerModifiesExperience() throws Exception {
        Map<String, Object> body = Map.of("skillId", javaSkill.getId(), "yearsOfExperience", 9, "level", "EXPERT");
        mvc.perform(putAs(userA2, body, "/api/experiences/{id}", expA1.getId())).andExpect(status().isNotFound());
        mvc.perform(putAs(adminA, body, "/api/experiences/{id}", expA1.getId())).andExpect(status().isForbidden());
        mvc.perform(putAs(adminB, body, "/api/experiences/{id}", expA1.getId())).andExpect(status().isNotFound());
        mvc.perform(deleteAs(userB1, "/api/experiences/{id}", expA1.getId())).andExpect(status().isNotFound());
        mvc.perform(putAs(userA1, body, "/api/experiences/{id}", expA1.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.yearsOfExperience").value(9));
    }

    @Test
    void companyAdminReadsOwnTenantExperiencesOnly() throws Exception {
        mvc.perform(getAs(adminA, "/api/experiences")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(userA1.getId()));
        mvc.perform(getAs(adminA, "/api/experiences/user/{id}", userB1.getId())).andExpect(status().isNotFound());
        mvc.perform(getAs(adminA, "/api/experiences/skill/{id}", javaSkill.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        String body = mvc.perform(getAs(adminA, "/api/experiences")).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("password").doesNotContain("$2a$");
    }

    @Test
    void superAdminHasNoAccessToTenantExperiences() throws Exception {
        mvc.perform(getAs(superAdmin, "/api/experiences")).andExpect(status().isForbidden());
    }

    // ---------- Skill catalogue (P14) ----------
    @Test
    void onlySuperAdminWritesGlobalCatalogue() throws Exception {
        mvc.perform(postAs(adminB, Map.of("name", "TenantB-only"), "/api/skills")).andExpect(status().isForbidden());
        mvc.perform(postAs(userA1, Map.of("name", "Mine"), "/api/skills")).andExpect(status().isForbidden());
        mvc.perform(deleteAs(adminA, "/api/skills/{id}", sqlSkill.getId())).andExpect(status().isForbidden());
        mvc.perform(getAs(userA1, "/api/skills")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

        mvc.perform(postAs(superAdmin, Map.of("name", "Kotlin"), "/api/skills")).andExpect(status().isOk());
        mvc.perform(postAs(superAdmin, Map.of("name", "kotlin"), "/api/skills")).andExpect(status().isConflict());
    }

    @Test
    void skillInUseCannotBeDeleted() throws Exception {
        mvc.perform(deleteAs(superAdmin, "/api/skills/{id}", javaSkill.getId())).andExpect(status().isConflict());
        assertThat(experiences.findById(expA1.getId())).isPresent();
        mvc.perform(deleteAs(superAdmin, "/api/skills/{id}", sqlSkill.getId())).andExpect(status().isNoContent());
    }
}
