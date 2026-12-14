package com.samad.skillMapr_api.security;

import com.samad.skillMapr_api.repositories.LearningAssignmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Phase 6: learning paths, assignment and progress. */
class LearningPathTest extends AbstractIntegrationTest {

    @Autowired LearningAssignmentRepository learningAssignments;

    private Map<String, Object> path(List<Map<String, Object>> steps) {
        Map<String, Object> m = new HashMap<>();
        m.put("title", "Java basics");
        m.put("description", "Start here");
        m.put("targetSkillId", javaSkill.getId());
        m.put("steps", steps);
        return m;
    }

    private Map<String, Object> step(Long id, String title, String url) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", id);
        m.put("title", title);
        m.put("url", url);
        return m;
    }

    private com.fasterxml.jackson.databind.JsonNode createPath() throws Exception {
        var res = mvc.perform(postAs(adminA, path(List.of(step(null, "Read the tutorial", "https://dev.java/learn"),
                        step(null, "Build a CLI", null))), "/api/learning-paths"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(2))
                .andExpect(jsonPath("$.steps[0].position").value(0))
                .andExpect(jsonPath("$.targetSkillName").value("Java")).andReturn();
        return json.readTree(res.getResponse().getContentAsString());
    }

    private long assignToA1(long pathId, LocalDate due) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("userIds", List.of(userA1.getId()));
        body.put("dueDate", due == null ? null : due.toString());
        mvc.perform(postAs(adminA, body, "/api/learning-paths/{id}/assignments", pathId)).andExpect(status().isOk());
        return learningAssignments.findByPathIdAndUserId(pathId, userA1.getId()).orElseThrow().getId();
    }

    @Test
    void stepsAreRequiredAndLinksMustBeWeb() throws Exception {
        mvc.perform(postAs(adminA, path(List.of()), "/api/learning-paths")).andExpect(status().isBadRequest());
        mvc.perform(postAs(adminA, path(List.of(step(null, "Click", "javascript:alert(1)"))), "/api/learning-paths"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pathsAreCompanyScopedAndAdminOnly() throws Exception {
        long id = createPath().get("id").asLong();
        mvc.perform(getAs(adminB, "/api/learning-paths/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(getAs(adminB, "/api/learning-paths")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(getAs(userA1, "/api/learning-paths")).andExpect(status().isForbidden());
        mvc.perform(getAs(superAdmin, "/api/learning-paths")).andExpect(status().isForbidden());
    }

    @Test
    void onlyCollaboratorsOfTheCompanyCanBeAssigned() throws Exception {
        long id = createPath().get("id").asLong();
        mvc.perform(postAs(adminA, Map.of("userIds", List.of(userB1.getId())), "/api/learning-paths/{id}/assignments", id))
                .andExpect(status().isNotFound());
        mvc.perform(postAs(adminA, Map.of("userIds", List.of(adminA.getId())), "/api/learning-paths/{id}/assignments", id))
                .andExpect(status().isBadRequest());
        mvc.perform(postAs(adminA, Map.of("userIds", List.of(userA1.getId(), userA1.getId())), "/api/learning-paths/{id}/assignments", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(postAs(adminA, Map.of("userIds", List.of(userA1.getId())), "/api/learning-paths/{id}/assignments", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void progressIsCompletedStepsOverTotal() throws Exception {
        var path = createPath();
        long pathId = path.get("id").asLong();
        long step1 = path.get("steps").get(0).get("id").asLong();
        long step2 = path.get("steps").get(1).get("id").asLong();
        long assignmentId = assignToA1(pathId, null);

        mvc.perform(getAs(userA1, "/api/me/learning")).andExpect(jsonPath("$[0].progressPercent").value(0));
        mvc.perform(putAs(userA1, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, step1))
                .andExpect(status().isOk()).andExpect(jsonPath("$.progressPercent").value(50))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
        mvc.perform(putAs(userA1, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, step2))
                .andExpect(jsonPath("$.progressPercent").value(100)).andExpect(jsonPath("$.completedAt").isNotEmpty());
        mvc.perform(getAs(adminA, "/api/learning-paths/{id}/assignments", pathId))
                .andExpect(jsonPath("$[0].progressPercent").value(100));
        mvc.perform(putAs(userA1, Map.of("done", false), "/api/me/learning/{a}/steps/{s}", assignmentId, step2))
                .andExpect(jsonPath("$.progressPercent").value(50)).andExpect(jsonPath("$.completedAt").doesNotExist());
    }

    @Test
    void collaboratorsCannotTouchOthersProgress() throws Exception {
        var path = createPath();
        long pathId = path.get("id").asLong();
        long step1 = path.get("steps").get(0).get("id").asLong();
        long assignmentId = assignToA1(pathId, null);
        mvc.perform(putAs(userA2, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, step1))
                .andExpect(status().isNotFound());
        mvc.perform(putAs(userB1, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, step1))
                .andExpect(status().isNotFound());
        mvc.perform(putAs(userA1, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, 99999))
                .andExpect(status().isNotFound());
        mvc.perform(getAs(userA2, "/api/me/learning")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void editingStepsKeepsProgressOnKeptStepsAndReopensCompletion() throws Exception {
        var path = createPath();
        long pathId = path.get("id").asLong();
        long step1 = path.get("steps").get(0).get("id").asLong();
        long step2 = path.get("steps").get(1).get("id").asLong();
        long assignmentId = assignToA1(pathId, null);
        mvc.perform(putAs(userA1, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, step1));
        mvc.perform(putAs(userA1, Map.of("done", true), "/api/me/learning/{a}/steps/{s}", assignmentId, step2));

        mvc.perform(putAs(adminA, path(List.of(step(step1, "Read the tutorial", null), step(step2, "Build a CLI", null),
                        step(null, "Write tests", null))), "/api/learning-paths/{id}", pathId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.completedCount").value(0));
        mvc.perform(getAs(userA1, "/api/me/learning"))
                .andExpect(jsonPath("$[0].completedSteps").value(2))
                .andExpect(jsonPath("$[0].progressPercent").value(67))
                .andExpect(jsonPath("$[0].completedAt").doesNotExist());

        // Removing a step drops its progress.
        mvc.perform(putAs(adminA, path(List.of(step(step2, "Build a CLI", null))), "/api/learning-paths/{id}", pathId))
                .andExpect(status().isOk());
        mvc.perform(getAs(userA1, "/api/me/learning"))
                .andExpect(jsonPath("$[0].totalSteps").value(1))
                .andExpect(jsonPath("$[0].progressPercent").value(100));
        mvc.perform(putAs(adminA, path(List.of(step(12345L, "Foreign", null))), "/api/learning-paths/{id}", pathId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void overdueIsReportedAndDeletingPathRemovesAssignments() throws Exception {
        long pathId = createPath().get("id").asLong();
        assignToA1(pathId, LocalDate.now().minusDays(1));
        mvc.perform(getAs(userA1, "/api/me/learning")).andExpect(jsonPath("$[0].overdue").value(true));
        mvc.perform(deleteAs(adminA, "/api/learning-paths/{id}", pathId)).andExpect(status().isNoContent());
        assertThat(learningAssignments.count()).isZero();
        mvc.perform(getAs(userA1, "/api/me/learning")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unassignRemovesTheAssignment() throws Exception {
        long pathId = createPath().get("id").asLong();
        assignToA1(pathId, null);
        mvc.perform(deleteAs(adminB, "/api/learning-paths/{id}/assignments/{u}", pathId, userA1.getId())).andExpect(status().isNotFound());
        mvc.perform(deleteAs(adminA, "/api/learning-paths/{id}/assignments/{u}", pathId, userA1.getId())).andExpect(status().isNoContent());
        assertThat(learningAssignments.count()).isZero();
    }
}
