package com.samad.skillMapr_api.services;

import com.samad.skillMapr_api.dto.Project.ProjectResponse;
import com.samad.skillMapr_api.dto.Staffing.CollaboratorProjectResponse;
import com.samad.skillMapr_api.dto.Staffing.ProjectAssignmentResponse;
import com.samad.skillMapr_api.dto.Staffing.ProjectRequestResponse;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.models.ProjectAssignment;
import com.samad.skillMapr_api.models.ProjectRequest;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.ProjectAssignmentRepository;
import com.samad.skillMapr_api.repositories.ProjectRepository;
import com.samad.skillMapr_api.repositories.ProjectRequestRepository;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Project staffing (approved product decision, Phase 5):
 * - collaborators see their company's OPEN projects and request to join (optional message);
 * - at most one PENDING request per collaborator and project; a PENDING request can be withdrawn;
 *   a new request is allowed after a rejection or withdrawal;
 * - a Company Administrator approves or rejects requests; approval creates exactly one assignment;
 * - a Company Administrator can also assign a company member directly (this approves any pending request);
 * - CLOSED projects accept no requests, approvals or assignments; there is no capacity limit.
 * Everything is scoped to the caller's company; out-of-scope ids are reported as 404.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class StaffingService {

    private final ProjectRepository projectRepository;
    private final ProjectRequestRepository requestRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    // ------------------------------------------------------------------ Company Administrator

    @Transactional(readOnly = true)
    public List<ProjectRequestResponse> companyRequests(String status) {
        ProjectRequest.Status s = parseRequestStatus(status == null || status.isBlank() ? "PENDING" : status);
        return requestRepository.findByProjectCompanyIdAndStatusOrderByCreatedAtAsc(currentUser.requireCompanyId(), s)
                .stream().map(ProjectRequestResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectRequestResponse> projectRequests(Long projectId) {
        Project project = companyProject(projectId);
        return requestRepository.findByProjectIdOrderByCreatedAtDesc(project.getId()).stream()
                .map(ProjectRequestResponse::fromEntity).toList();
    }

    public ProjectRequestResponse approve(Long requestId, String reason) {
        ProjectRequest request = companyPendingRequest(requestId);
        Project project = request.getProject();
        requireNotClosed(project);
        if (!request.getUser().isActive()) {
            throw ApiException.conflict("The collaborator's account is deactivated");
        }
        if (!assignmentRepository.existsByProjectIdAndUserId(project.getId(), request.getUser().getId())) {
            assignmentRepository.save(ProjectAssignment.builder()
                    .project(project).user(request.getUser()).assignedBy(me()).build());
        }
        decide(request, ProjectRequest.Status.APPROVED, reason);
        return ProjectRequestResponse.fromEntity(request);
    }

    public ProjectRequestResponse reject(Long requestId, String reason) {
        ProjectRequest request = companyPendingRequest(requestId);
        decide(request, ProjectRequest.Status.REJECTED, reason);
        return ProjectRequestResponse.fromEntity(request);
    }

    @Transactional(readOnly = true)
    public List<ProjectAssignmentResponse> assignments(Long projectId) {
        Project project = companyProject(projectId);
        return assignmentRepository.findByProjectIdOrderByAssignedAtAsc(project.getId()).stream()
                .map(ProjectAssignmentResponse::fromEntity).toList();
    }

    public ProjectAssignmentResponse assign(Long projectId, Long userId) {
        Project project = companyProject(projectId);
        requireNotClosed(project);
        User user = userRepository.findByIdAndCompanyId(userId, currentUser.requireCompanyId())
                .orElseThrow(() -> ApiException.notFound("User"));
        if (!user.isActive()) {
            throw ApiException.conflict("Cannot assign a deactivated account");
        }
        if (assignmentRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw ApiException.conflict("This person is already assigned to the project");
        }
        ProjectAssignment assignment = assignmentRepository.save(ProjectAssignment.builder()
                .project(project).user(user).assignedBy(me()).build());
        // A direct assignment settles any pending request for the same project.
        requestRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .filter(r -> r.getUser().getId().equals(userId) && r.getStatus() == ProjectRequest.Status.PENDING)
                .forEach(r -> decide(r, ProjectRequest.Status.APPROVED, "Assigned directly"));
        return ProjectAssignmentResponse.fromEntity(assignment);
    }

    public void unassign(Long projectId, Long userId) {
        companyProject(projectId);
        ProjectAssignment assignment = assignmentRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> ApiException.notFound("Assignment"));
        assignmentRepository.delete(assignment);
    }

    // ------------------------------------------------------------------ Collaborator self-service

    /** OPEN projects of the caller's company plus any project the caller is assigned to. */
    @Transactional(readOnly = true)
    public List<CollaboratorProjectResponse> myProjects() {
        Long companyId = currentUser.requireCompanyId();
        Long me = currentUser.get().id();
        Map<Long, ProjectAssignment> assigned = assignmentRepository.findByUserIdOrderByAssignedAtDesc(me).stream()
                .collect(Collectors.toMap(a -> a.getProject().getId(), Function.identity()));
        Map<Long, ProjectRequest> latestRequest = requestRepository.findByUserIdOrderByCreatedAtDesc(me).stream()
                .collect(Collectors.toMap(r -> r.getProject().getId(), Function.identity(), (first, older) -> first));

        Map<Long, Project> visible = projectRepository.findByCompanyIdAndStatusOrderByNameAsc(companyId, Project.Status.OPEN)
                .stream().collect(Collectors.toMap(Project::getId, Function.identity(), (a, b) -> a, java.util.LinkedHashMap::new));
        assigned.values().forEach(a -> visible.putIfAbsent(a.getProject().getId(), a.getProject()));

        return visible.values().stream()
                .sorted(Comparator.comparing(Project::getName, String.CASE_INSENSITIVE_ORDER))
                .map(p -> view(p, assigned.get(p.getId()), latestRequest.get(p.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CollaboratorProjectResponse myProject(Long projectId) {
        Long me = currentUser.get().id();
        Project project = companyProject(projectId);
        var assignment = assignmentRepository.findByProjectIdAndUserId(projectId, me).orElse(null);
        var latest = requestRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .filter(r -> r.getUser().getId().equals(me)).findFirst().orElse(null);
        if (project.getStatus() != Project.Status.OPEN && assignment == null && latest == null) {
            throw ApiException.notFound("Project");
        }
        return view(project, assignment, latest);
    }

    public ProjectRequestResponse requestToJoin(Long projectId, String message) {
        Long me = currentUser.get().id();
        Project project = companyProject(projectId);
        if (assignmentRepository.existsByProjectIdAndUserId(projectId, me)) {
            throw ApiException.conflict("You are already assigned to this project");
        }
        if (project.getStatus() != Project.Status.OPEN) {
            throw ApiException.conflict("This project is not open for requests");
        }
        if (requestRepository.existsByProjectIdAndUserIdAndStatus(projectId, me, ProjectRequest.Status.PENDING)) {
            throw ApiException.conflict("You already have a pending request for this project");
        }
        ProjectRequest saved = requestRepository.save(ProjectRequest.builder()
                .project(project).user(me())
                .message(message == null || message.isBlank() ? null : message.trim())
                .build());
        return ProjectRequestResponse.fromEntity(requestRepository.findWithDetailsById(saved.getId()).orElseThrow());
    }

    public ProjectRequestResponse withdraw(Long requestId) {
        ProjectRequest request = requestRepository.findWithDetailsById(requestId)
                .filter(r -> r.getUser().getId().equals(currentUser.get().id()))
                .orElseThrow(() -> ApiException.notFound("Request"));
        if (request.getStatus() != ProjectRequest.Status.PENDING) {
            throw ApiException.conflict("Only pending requests can be withdrawn");
        }
        request.setStatus(ProjectRequest.Status.WITHDRAWN);
        return ProjectRequestResponse.fromEntity(request);
    }

    @Transactional(readOnly = true)
    public List<ProjectRequestResponse> myRequests() {
        return requestRepository.findByUserIdOrderByCreatedAtDesc(currentUser.get().id()).stream()
                .map(ProjectRequestResponse::fromEntity).toList();
    }

    // ------------------------------------------------------------------ helpers

    private CollaboratorProjectResponse view(Project p, ProjectAssignment assignment, ProjectRequest latest) {
        return new CollaboratorProjectResponse(ProjectResponse.fromEntity(p), assignment != null,
                assignment != null ? assignment.getAssignedAt() : null,
                latest != null ? latest.getStatus().name() : null,
                latest != null && latest.getStatus() == ProjectRequest.Status.PENDING ? latest.getId() : null);
    }

    private void decide(ProjectRequest request, ProjectRequest.Status status, String reason) {
        request.setStatus(status);
        request.setDecisionReason(reason == null || reason.isBlank() ? null : reason.trim());
        request.setDecidedBy(me());
        request.setDecidedAt(LocalDateTime.now());
    }

    private ProjectRequest companyPendingRequest(Long requestId) {
        Long companyId = currentUser.requireCompanyId();
        ProjectRequest request = requestRepository.findWithDetailsById(requestId)
                .filter(r -> r.getProject().getCompany().getId().equals(companyId))
                .orElseThrow(() -> ApiException.notFound("Request"));
        if (request.getStatus() != ProjectRequest.Status.PENDING) {
            throw ApiException.conflict("Only pending requests can be decided");
        }
        return request;
    }

    private Project companyProject(Long projectId) {
        return projectRepository.findByIdAndCompanyId(projectId, currentUser.requireCompanyId())
                .orElseThrow(() -> ApiException.notFound("Project"));
    }

    private static void requireNotClosed(Project project) {
        if (project.getStatus() == Project.Status.CLOSED) {
            throw ApiException.conflict("The project is closed");
        }
    }

    private User me() {
        return userRepository.getReferenceById(currentUser.get().id());
    }

    private static ProjectRequest.Status parseRequestStatus(String status) {
        try {
            return ProjectRequest.Status.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Unknown request status");
        }
    }
}
