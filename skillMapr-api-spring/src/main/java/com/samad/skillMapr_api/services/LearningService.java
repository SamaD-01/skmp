package com.samad.skillMapr_api.services;

import com.samad.skillMapr_api.dto.Learning.LearningAssignmentResponse;
import com.samad.skillMapr_api.dto.Learning.LearningPathRequest;
import com.samad.skillMapr_api.dto.Learning.LearningPathResponse;
import com.samad.skillMapr_api.dto.Learning.MyLearningResponse;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.LearningAssignment;
import com.samad.skillMapr_api.models.LearningPath;
import com.samad.skillMapr_api.models.LearningStep;
import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.LearningAssignmentRepository;
import com.samad.skillMapr_api.repositories.LearningPathRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Learning paths (approved product decision, Phase 6):
 * - a Company Administrator creates paths of ordered steps (title + optional web link), optionally
 *   targeting a catalogue skill, and assigns them to collaborators with an optional due date;
 * - collaborators tick steps done/undone; progress = completed steps / total steps;
 *   the assignment is complete when every step is done;
 * - completion does not change skill validation status.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LearningService {

    private final LearningPathRepository pathRepository;
    private final LearningAssignmentRepository assignmentRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final CurrentUser currentUser;

    // ------------------------------------------------------------------ Company Administrator

    @Transactional(readOnly = true)
    public List<LearningPathResponse> list() {
        Long companyId = currentUser.requireCompanyId();
        Map<Long, List<LearningAssignment>> byPath = assignmentRepository.findByPathCompanyId(companyId).stream()
                .collect(Collectors.groupingBy(a -> a.getPath().getId()));
        return pathRepository.findByCompanyIdOrderByTitleAsc(companyId).stream()
                .map(p -> toResponse(p, byPath.getOrDefault(p.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public LearningPathResponse get(Long id) {
        LearningPath path = companyPath(id);
        return toResponse(path, assignmentRepository.findByPathIdOrderByAssignedAtAsc(id));
    }

    public LearningPathResponse create(LearningPathRequest req) {
        Long companyId = currentUser.requireCompanyId();
        LearningPath path = LearningPath.builder()
                .company(companyRepository.getReferenceById(companyId))
                .createdBy(userRepository.getReferenceById(currentUser.get().id()))
                .build();
        apply(path, req);
        pathRepository.save(path);
        return toResponse(path, List.of());
    }

    public LearningPathResponse update(Long id, LearningPathRequest req) {
        LearningPath path = companyPath(id);
        apply(path, req);
        pathRepository.flush();
        List<LearningAssignment> assignments = assignmentRepository.findByPathIdOrderByAssignedAtAsc(id);
        assignments.forEach(a -> refreshCompletion(a, path));
        return toResponse(path, assignments);
    }

    public void delete(Long id) {
        pathRepository.delete(companyPath(id));
    }

    @Transactional(readOnly = true)
    public List<LearningAssignmentResponse> assignments(Long pathId) {
        LearningPath path = companyPath(pathId);
        return assignmentRepository.findByPathIdOrderByAssignedAtAsc(pathId).stream()
                .map(a -> toAssignmentResponse(a, path)).toList();
    }

    /** Assigns the path to collaborators of the company; people already assigned are left unchanged. */
    public List<LearningAssignmentResponse> assign(Long pathId, List<Long> userIds, LocalDate dueDate) {
        LearningPath path = companyPath(pathId);
        Long companyId = currentUser.requireCompanyId();
        User assignedBy = userRepository.getReferenceById(currentUser.get().id());
        for (Long userId : new LinkedHashSet<>(userIds)) {
            User user = userRepository.findByIdAndCompanyId(userId, companyId)
                    .orElseThrow(() -> ApiException.notFound("User"));
            if (user.getRole() != Role.USER) {
                throw ApiException.badRequest("Learning paths can only be assigned to collaborators");
            }
            if (!user.isActive()) {
                throw ApiException.conflict("Cannot assign a deactivated account: " + user.getFullName());
            }
            if (!assignmentRepository.existsByPathIdAndUserId(pathId, userId)) {
                assignmentRepository.save(LearningAssignment.builder()
                        .path(path).user(user).dueDate(dueDate).assignedBy(assignedBy).build());
            }
        }
        return assignments(pathId);
    }

    public void unassign(Long pathId, Long userId) {
        companyPath(pathId);
        assignmentRepository.delete(assignmentRepository.findByPathIdAndUserId(pathId, userId)
                .orElseThrow(() -> ApiException.notFound("Assignment")));
    }

    // ------------------------------------------------------------------ Collaborator self-service

    @Transactional(readOnly = true)
    public List<MyLearningResponse> mine() {
        return assignmentRepository.findByUserIdOrderByAssignedAtDesc(currentUser.get().id()).stream()
                .map(this::toMine).toList();
    }

    public MyLearningResponse setStep(Long assignmentId, Long stepId, boolean done) {
        LearningAssignment a = assignmentRepository.findByIdAndUserId(assignmentId, currentUser.get().id())
                .orElseThrow(() -> ApiException.notFound("Learning assignment"));
        boolean stepInPath = a.getPath().getSteps().stream().anyMatch(s -> s.getId().equals(stepId));
        if (!stepInPath) {
            throw ApiException.notFound("Step");
        }
        if (done) {
            a.getCompletedSteps().putIfAbsent(stepId, LocalDateTime.now());
        } else {
            a.getCompletedSteps().remove(stepId);
        }
        refreshCompletion(a, a.getPath());
        return toMine(a);
    }

    // ------------------------------------------------------------------ helpers

    private void apply(LearningPath path, LearningPathRequest req) {
        path.setTitle(req.title().trim());
        path.setDescription(blankToNull(req.description()));
        path.setTargetSkill(req.targetSkillId() == null ? null : skillRepository.findById(req.targetSkillId())
                .orElseThrow(() -> ApiException.badRequest("Unknown target skill")));

        Map<Long, LearningStep> existing = path.getSteps().stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toMap(LearningStep::getId, Function.identity()));
        Set<Long> seen = new HashSet<>();
        List<LearningStep> ordered = new ArrayList<>();
        int position = 0;
        for (LearningPathRequest.Step in : req.steps()) {
            LearningStep step;
            if (in.id() != null) {
                step = existing.get(in.id());
                if (step == null || !seen.add(in.id())) {
                    throw ApiException.badRequest("Unknown or duplicate step id: " + in.id());
                }
            } else {
                step = LearningStep.builder().path(path).build();
            }
            step.setPosition(position++);
            step.setTitle(in.title().trim());
            step.setUrl(blankToNull(in.url()));
            ordered.add(step);
        }
        // Mutate the managed collection in place so orphan removal deletes dropped steps.
        path.getSteps().clear();
        path.getSteps().addAll(ordered);
    }

    private void refreshCompletion(LearningAssignment a, LearningPath path) {
        int total = path.getSteps().size();
        int done = completedCount(a, path);
        if (total > 0 && done == total) {
            if (a.getCompletedAt() == null) {
                a.setCompletedAt(LocalDateTime.now());
            }
        } else {
            a.setCompletedAt(null);
        }
    }

    private static int completedCount(LearningAssignment a, LearningPath path) {
        return (int) path.getSteps().stream().filter(s -> a.getCompletedSteps().containsKey(s.getId())).count();
    }

    private static int percent(int done, int total) {
        return total == 0 ? 0 : Math.round(done * 100f / total);
    }

    private static boolean overdue(LearningAssignment a) {
        return a.getCompletedAt() == null && a.getDueDate() != null && a.getDueDate().isBefore(LocalDate.now());
    }

    private LearningPathResponse toResponse(LearningPath p, List<LearningAssignment> assignments) {
        long completed = assignments.stream().filter(a -> a.getCompletedAt() != null).count();
        return LearningPathResponse.fromEntity(p, assignments.size(), completed);
    }

    private LearningAssignmentResponse toAssignmentResponse(LearningAssignment a, LearningPath path) {
        int total = path.getSteps().size();
        int done = completedCount(a, path);
        User u = a.getUser();
        return new LearningAssignmentResponse(a.getId(), path.getId(), path.getTitle(), u.getId(), u.getFullName(),
                u.getEmail(), a.getDueDate(), a.getAssignedAt(), a.getCompletedAt(), done, total,
                percent(done, total), overdue(a));
    }

    private MyLearningResponse toMine(LearningAssignment a) {
        LearningPath p = a.getPath();
        var steps = p.getSteps().stream().map(s -> new MyLearningResponse.Step(s.getId(), s.getPosition(), s.getTitle(),
                s.getUrl(), a.getCompletedSteps().containsKey(s.getId()), a.getCompletedSteps().get(s.getId()))).toList();
        int done = (int) steps.stream().filter(MyLearningResponse.Step::done).count();
        return new MyLearningResponse(a.getId(), p.getId(), p.getTitle(), p.getDescription(),
                p.getTargetSkill() != null ? p.getTargetSkill().getName() : null, a.getDueDate(), a.getAssignedAt(),
                a.getCompletedAt(), steps, done, steps.size(), percent(done, steps.size()), overdue(a));
    }

    private LearningPath companyPath(Long id) {
        return pathRepository.findByIdAndCompanyId(id, currentUser.requireCompanyId())
                .orElseThrow(() -> ApiException.notFound("Learning path"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
