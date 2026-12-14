package com.samad.skillMapr_api.security;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Phase 4: self-declared skills are PENDING until a company admin of the same company reviews them. */
class SkillValidationTest extends AbstractIntegrationTest {

    private Map<String, Object> declaration(long skillId, String level) {
        Map<String, Object> m = new HashMap<>();
        m.put("skillId", skillId);
        m.put("yearsOfExperience", 1);
        m.put("level", level);
        return m;
    }

    @Test
    void newDeclarationIsPendingAndCannotBeSelfCertified() throws Exception {
        var body = declaration(sqlSkill.getId(), "BEGINNER");
        body.put("status", "APPROVED");
        mvc.perform(postAs(userA2, body, "/api/experiences")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.reviewedByName").doesNotExist());
    }

    @Test
    void duplicateDeclarationIsRejected() throws Exception {
        mvc.perform(postAs(userA1, declaration(javaSkill.getId(), "EXPERT"), "/api/experiences"))
                .andExpect(status().isConflict());
    }

    @Test
    void reviewQueueIsScopedToTheCompany() throws Exception {
        mvc.perform(getAs(adminA, "/api/experiences/pending")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userFullName").value("User A1"));
        mvc.perform(postAs(adminB, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isNotFound());
        mvc.perform(getAs(superAdmin, "/api/experiences/pending")).andExpect(status().isForbidden());
        mvc.perform(getAs(userA1, "/api/experiences/pending")).andExpect(status().isForbidden());
    }

    @Test
    void collaboratorCannotApprove() throws Exception {
        mvc.perform(postAs(userA2, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isForbidden());
        mvc.perform(postAs(userA1, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isForbidden());
    }

    @Test
    void approvalRecordsReviewerAndCanOnlyHappenOnce() throws Exception {
        mvc.perform(postAs(adminA, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedByName").value("Admin A"))
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());
        mvc.perform(postAs(adminA, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isConflict());
        mvc.perform(getAs(adminA, "/api/experiences/pending")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectionKeepsReason() throws Exception {
        mvc.perform(postAs(adminA, Map.of("reason", "Please add project evidence"), "/api/experiences/{id}/reject", expA1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Please add project evidence"));
        mvc.perform(getAs(userA1, "/api/experiences/mine")).andExpect(jsonPath("$[0].status").value("REJECTED"));
    }

    @Test
    void editingAnApprovedDeclarationSendsItBackToPending() throws Exception {
        mvc.perform(postAs(adminA, Map.of(), "/api/experiences/{id}/approve", expA1.getId())).andExpect(status().isOk());
        mvc.perform(putAs(userA1, declaration(javaSkill.getId(), "EXPERT"), "/api/experiences/{id}", expA1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.reviewedByName").doesNotExist());
    }

    @Test
    void adminCannotReviewOwnDeclaration() throws Exception {
        var res = mvc.perform(postAs(adminA, declaration(sqlSkill.getId(), "ADVANCED"), "/api/experiences"))
                .andExpect(status().isOk()).andReturn();
        mvc.perform(postAs(adminA, Map.of(), "/api/experiences/{id}/approve", idFrom(res, "id"))).andExpect(status().isForbidden());
    }

    @Test
    void rejectionReasonIsBounded() throws Exception {
        mvc.perform(postAs(adminA, Map.of("reason", "x".repeat(501)), "/api/experiences/{id}/reject", expA1.getId()))
                .andExpect(status().isBadRequest());
    }
}
