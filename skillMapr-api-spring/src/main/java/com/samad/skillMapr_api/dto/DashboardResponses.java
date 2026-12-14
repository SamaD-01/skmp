package com.samad.skillMapr_api.dto;

import com.samad.skillMapr_api.dto.Learning.MyLearningResponse;

import java.util.List;

/** Dashboard payloads. Every figure is computed from persisted data (no placeholders). */
public final class DashboardResponses {

    private DashboardResponses() {
    }

    public record Platform(long activeCompanies, long suspendedCompanies, long archivedCompanies,
                           long companiesCreatedLast30Days, long companyAdmins, long collaborators,
                           long catalogueSkills) {
    }

    public record NamedCount(String name, long count) {
    }

    public record Company(long collaborators, long activeCollaborators, long companyAdmins,
                          long pendingSkillReviews, long approvedSkills, long pendingProjectRequests,
                          long openProjects, long inProgressProjects, long closedProjects,
                          long learningPaths, long learningInProgress, long learningCompleted, long learningOverdue,
                          List<NamedCount> topApprovedSkills) {
    }

    public record Me(long pendingSkills, long approvedSkills, long rejectedSkills, long assignedProjects,
                     long pendingProjectRequests, long learningAssigned, long learningCompleted, long learningOverdue,
                     List<MyLearningResponse> upcomingLearning) {
    }
}
