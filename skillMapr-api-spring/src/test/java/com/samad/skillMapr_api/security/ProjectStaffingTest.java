package com.samad.skillMapr_api.security;

import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.repositories.ProjectAssignmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Phase 5: project join requests, decisions and assignments. */
class ProjectStaffingTest extends AbstractIntegrationTest {

    @Autowired ProjectAssignmentRepository assignments;

    private long requestJoin(com.samad.skillMapr_api.models.User u, long projectId) throws Exception {
        var res = mvc.perform(postAs(u, Map.of("message", "I know Java"), "/api/me/projects/{id}/requests", projectId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        return idFrom(res, "id");
    }

    @Test
    void collaboratorSeesOnlyOpenProjectsOfOwnCompany() throws Exception {
        mvc.perform(getAs(userA1, "/api/me/projects")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].project.name").value("Project A"))
                .andExpect(jsonPath("$[0].assigned").value(false));
        mvc.perform(getAs(userA1, "/api/me/projects/{id}", projectB.getId())).andExpect(status().isNotFound());
        mvc.perform(postAs(userA1, Map.of(), "/api/me/projects/{id}/requests", projectB.getId())).andExpect(status().isNotFound());
    }

    @Test
    void approvalCreatesExactlyOneAssignment() throws Exception {
        long requestId = requestJoin(userA1, projectA.getId());
        mvc.perform(postAs(userA1, Map.of(), "/api/me/projects/{id}/requests", projectA.getId())).andExpect(status().isConflict());

        mvc.perform(getAs(adminA, "/api/projects/requests")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(postAs(adminA, Map.of(), "/api/projects/requests/{id}/approve", requestId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedByName").value("Admin A"));
        mvc.perform(postAs(adminA, Map.of(), "/api/projects/requests/{id}/approve", requestId)).andExpect(status().isConflict());

        assertThat(assignments.findByProjectIdOrderByAssignedAtAsc(projectA.getId())).hasSize(1);
        mvc.perform(getAs(userA1, "/api/me/projects")).andExpect(jsonPath("$[0].assigned").value(true));
        mvc.perform(postAs(userA1, Map.of(), "/api/me/projects/{id}/requests", projectA.getId())).andExpect(status().isConflict());
    }

    @Test
    void otherTenantAdminCannotSeeOrDecideRequests() throws Exception {
        long requestId = requestJoin(userA1, projectA.getId());
        mvc.perform(getAs(adminB, "/api/projects/requests")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(postAs(adminB, Map.of(), "/api/projects/requests/{id}/approve", requestId)).andExpect(status().isNotFound());
        mvc.perform(postAs(adminB, Map.of(), "/api/projects/requests/{id}/reject", requestId)).andExpect(status().isNotFound());
        mvc.perform(getAs(adminB, "/api/projects/{id}/requests", projectA.getId())).andExpect(status().isNotFound());
    }

    @Test
    void collaboratorsCannotDecideAndAdminsCannotUseSelfService() throws Exception {
        long requestId = requestJoin(userA1, projectA.getId());
        mvc.perform(postAs(userA2, Map.of(), "/api/projects/requests/{id}/approve", requestId)).andExpect(status().isForbidden());
        mvc.perform(getAs(adminA, "/api/me/projects")).andExpect(status().isForbidden());
        mvc.perform(getAs(superAdmin, "/api/me/projects")).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheOwnerWithdrawsAndOnlyWhilePending() throws Exception {
        long requestId = requestJoin(userA1, projectA.getId());
        mvc.perform(postAs(userA2, Map.of(), "/api/me/project-requests/{id}/withdraw", requestId)).andExpect(status().isNotFound());
        mvc.perform(postAs(userA1, Map.of(), "/api/me/project-requests/{id}/withdraw", requestId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("WITHDRAWN"));
        mvc.perform(postAs(userA1, Map.of(), "/api/me/project-requests/{id}/withdraw", requestId)).andExpect(status().isConflict());
        mvc.perform(postAs(adminA, Map.of(), "/api/projects/requests/{id}/approve", requestId)).andExpect(status().isConflict());
    }

    @Test
    void newRequestIsAllowedAfterRejection() throws Exception {
        long first = requestJoin(userA1, projectA.getId());
        mvc.perform(postAs(adminA, Map.of("reason", "Team is full"), "/api/projects/requests/{id}/reject", first))
                .andExpect(jsonPath("$.status").value("REJECTED")).andExpect(jsonPath("$.decisionReason").value("Team is full"));
        requestJoin(userA1, projectA.getId());
        mvc.perform(getAs(userA1, "/api/me/project-requests")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void closedProjectsAcceptNoRequestsOrApprovals() throws Exception {
        long requestId = requestJoin(userA1, projectA.getId());
        mvc.perform(putAs(adminA, Map.of("status", "CLOSED"), "/api/projects/{id}", projectA.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        mvc.perform(postAs(adminA, Map.of(), "/api/projects/requests/{id}/approve", requestId)).andExpect(status().isConflict());
        mvc.perform(postAs(userA2, Map.of(), "/api/me/projects/{id}/requests", projectA.getId())).andExpect(status().isConflict());
        mvc.perform(getAs(userA2, "/api/me/projects")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(postAs(adminA, Map.of("userId", userA2.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void directAssignmentIsScopedAndSettlesPendingRequest() throws Exception {
        long requestId = requestJoin(userA1, projectA.getId());
        mvc.perform(postAs(adminA, Map.of("userId", userB1.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isNotFound());
        mvc.perform(postAs(adminB, Map.of("userId", userB1.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isNotFound());
        mvc.perform(postAs(adminA, Map.of("userId", userA1.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userFullName").value("User A1"));
        mvc.perform(postAs(adminA, Map.of("userId", userA1.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isConflict());
        mvc.perform(getAs(userA1, "/api/me/project-requests")).andExpect(jsonPath("$[0].id").value(requestId))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));
        mvc.perform(deleteAs(adminA, "/api/projects/{id}/assignments/{u}", projectA.getId(), userA1.getId()))
                .andExpect(status().isNoContent());
        assertThat(assignments.existsByProjectIdAndUserId(projectA.getId(), userA1.getId())).isFalse();
    }

    @Test
    void deactivatedAccountsCannotBeAssigned() throws Exception {
        userA2.setActive(false);
        users.save(userA2);
        mvc.perform(postAs(adminA, Map.of("userId", userA2.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void projectLifecycleFieldsAreValidated() throws Exception {
        mvc.perform(postAs(adminA, Map.of("name", "Dated", "startDate", "2027-02-01", "endDate", "2027-01-01"), "/api/projects"))
                .andExpect(status().isBadRequest());
        mvc.perform(postAs(adminA, Map.of("name", "Dated", "startDate", "2027-01-01", "endDate", "2027-02-01"), "/api/projects"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.startDate").value("2027-01-01"));
        mvc.perform(postAs(adminA, Map.of("name", "Bad", "status", "ARCHIVED"), "/api/projects")).andExpect(status().isBadRequest());
        assertThat(projects.findById(projectA.getId()).orElseThrow().getStatus()).isEqualTo(Project.Status.OPEN);
    }

    @Test
    void deletingAProjectRemovesItsRequestsAndAssignments() throws Exception {
        requestJoin(userA1, projectA.getId());
        mvc.perform(postAs(adminA, Map.of("userId", userA2.getId()), "/api/projects/{id}/assignments", projectA.getId()))
                .andExpect(status().isOk());
        mvc.perform(deleteAs(adminA, "/api/projects/{id}", projectA.getId())).andExpect(status().isNoContent());
        mvc.perform(getAs(userA1, "/api/me/project-requests")).andExpect(jsonPath("$.length()").value(0));
        assertThat(assignments.count()).isZero();
    }
}
