package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.dto.Learning.MyLearningResponse;
import com.samad.skillMapr_api.dto.Learning.StepProgressRequest;
import com.samad.skillMapr_api.dto.Staffing.CollaboratorProjectResponse;
import com.samad.skillMapr_api.dto.Staffing.JoinRequest;
import com.samad.skillMapr_api.dto.Staffing.ProjectRequestResponse;
import com.samad.skillMapr_api.services.LearningService;
import com.samad.skillMapr_api.services.StaffingService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Collaborator self-service. Every operation acts on the authenticated collaborator only. */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Collaborator", description = "Projects and learning of the signed-in collaborator")
public class MeController {

    private final StaffingService staffingService;
    private final LearningService learningService;

    @GetMapping("/projects")
    public ResponseEntity<List<CollaboratorProjectResponse>> projects() {
        return ResponseEntity.ok(staffingService.myProjects());
    }

    @GetMapping("/projects/{id}")
    public ResponseEntity<CollaboratorProjectResponse> project(@PathVariable Long id) {
        return ResponseEntity.ok(staffingService.myProject(id));
    }

    @PostMapping("/projects/{id}/requests")
    public ResponseEntity<ProjectRequestResponse> requestToJoin(@PathVariable Long id,
                                                                @Valid @RequestBody(required = false) JoinRequest body) {
        return ResponseEntity.ok(staffingService.requestToJoin(id, body == null ? null : body.message()));
    }

    @GetMapping("/project-requests")
    public ResponseEntity<List<ProjectRequestResponse>> requests() {
        return ResponseEntity.ok(staffingService.myRequests());
    }

    @PostMapping("/project-requests/{id}/withdraw")
    public ResponseEntity<ProjectRequestResponse> withdraw(@PathVariable Long id) {
        return ResponseEntity.ok(staffingService.withdraw(id));
    }

    @GetMapping("/learning")
    public ResponseEntity<List<MyLearningResponse>> learning() {
        return ResponseEntity.ok(learningService.mine());
    }

    @PutMapping("/learning/{assignmentId}/steps/{stepId}")
    public ResponseEntity<MyLearningResponse> setStep(@PathVariable Long assignmentId, @PathVariable Long stepId,
                                                      @Valid @RequestBody StepProgressRequest body) {
        return ResponseEntity.ok(learningService.setStep(assignmentId, stepId, body.done()));
    }
}
