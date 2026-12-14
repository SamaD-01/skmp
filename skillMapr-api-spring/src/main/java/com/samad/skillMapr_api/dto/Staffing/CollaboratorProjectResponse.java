package com.samad.skillMapr_api.dto.Staffing;

import com.samad.skillMapr_api.dto.Project.ProjectResponse;

import java.time.LocalDateTime;

/**
 * A project as seen by a collaborator: the project plus the caller's own relationship to it.
 * Never contains other collaborators' data.
 */
public record CollaboratorProjectResponse(ProjectResponse project, boolean assigned, LocalDateTime assignedAt,
                                          String myRequestStatus, Long myPendingRequestId) {
}
