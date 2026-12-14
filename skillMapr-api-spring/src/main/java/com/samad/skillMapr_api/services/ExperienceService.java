package com.samad.skillMapr_api.services;

import com.samad.skillMapr_api.dto.Experience.ExperienceRequest;
import com.samad.skillMapr_api.dto.Experience.ExperienceResponse;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.Experience;
import com.samad.skillMapr_api.repositories.ExperienceRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;
import com.samad.skillMapr_api.repositories.UserRepository;
import com.samad.skillMapr_api.security.AuthUser;
import com.samad.skillMapr_api.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Skill declarations ("experiences") and their validation (approved product decision, Phase 4):
 * - a tenant user declares a skill from the global catalogue with a level and years of experience;
 * - every new or edited declaration is PENDING and cannot be self-certified;
 * - a Company Administrator of the same company approves or rejects it (optional reason);
 *   nobody can review their own declaration; reviewer and time are recorded;
 * - collaborators only see their own declarations; the Super Administrator has no access.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ExperienceService {

    private final ExperienceRepository experienceRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public List<ExperienceResponse> list() {
        AuthUser me = currentUser.get();
        List<Experience> list = me.isCompanyAdmin()
                ? experienceRepository.findByUserCompanyIdOrderByCreatedAtDesc(currentUser.requireCompanyId())
                : experienceRepository.findByUserIdOrderBySkillNameAsc(me.id());
        return list.stream().map(ExperienceResponse::fromEntity).toList();
    }

    /** The authenticated user's own declarations (any tenant role). */
    @Transactional(readOnly = true)
    public List<ExperienceResponse> mine() {
        currentUser.requireCompanyId();
        return experienceRepository.findByUserIdOrderBySkillNameAsc(currentUser.get().id()).stream()
                .map(ExperienceResponse::fromEntity).toList();
    }

    /** Company Administrator review queue: PENDING declarations of the company, oldest first. */
    @Transactional(readOnly = true)
    public List<ExperienceResponse> pending() {
        requireCompanyAdmin();
        return experienceRepository.findByUserCompanyIdAndStatusOrderByCreatedAtAsc(
                        currentUser.requireCompanyId(), Experience.Status.PENDING).stream()
                .map(ExperienceResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ExperienceResponse get(Long id) {
        return ExperienceResponse.fromEntity(findVisible(id));
    }

    @Transactional(readOnly = true)
    public List<ExperienceResponse> byUser(Long userId) {
        AuthUser me = currentUser.get();
        boolean allowed = me.id().equals(userId) || (me.isCompanyAdmin()
                && userRepository.findByIdAndCompanyId(userId, currentUser.requireCompanyId()).isPresent());
        if (!allowed) {
            throw ApiException.notFound("User");
        }
        return experienceRepository.findByUserIdOrderBySkillNameAsc(userId).stream()
                .map(ExperienceResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<ExperienceResponse> bySkill(Long skillId) {
        AuthUser me = currentUser.get();
        var list = experienceRepository.findBySkillIdAndUserCompanyId(skillId, currentUser.requireCompanyId());
        return list.stream()
                .filter(e -> me.isCompanyAdmin() || e.getUser().getId().equals(me.id()))
                .map(ExperienceResponse::fromEntity).toList();
    }

    public ExperienceResponse create(ExperienceRequest req) {
        currentUser.requireCompanyId();
        Long me = currentUser.get().id();
        if (experienceRepository.existsByUserIdAndSkillId(me, req.getSkillId())) {
            throw ApiException.conflict("You have already declared this skill; edit the existing declaration");
        }
        Experience e = Experience.builder()
                .user(userRepository.getReferenceById(me))
                .skill(skillRepository.findById(req.getSkillId()).orElseThrow(() -> ApiException.badRequest("Unknown skill")))
                .description(req.getDescription())
                .yearsOfExperience(req.getYearsOfExperience())
                .level(req.getLevel())
                .status(Experience.Status.PENDING)
                .build();
        e = experienceRepository.save(e);
        return ExperienceResponse.fromEntity(experienceRepository.findWithUserById(e.getId()).orElseThrow());
    }

    /** Any change by the owner sends the declaration back to PENDING (an approval cannot be edited in place). */
    public ExperienceResponse update(Long id, ExperienceRequest req) {
        Experience e = findOwned(id);
        if (!e.getSkill().getId().equals(req.getSkillId())) {
            if (experienceRepository.existsByUserIdAndSkillId(e.getUser().getId(), req.getSkillId())) {
                throw ApiException.conflict("You have already declared this skill");
            }
            e.setSkill(skillRepository.findById(req.getSkillId()).orElseThrow(() -> ApiException.badRequest("Unknown skill")));
        }
        e.setDescription(req.getDescription());
        e.setYearsOfExperience(req.getYearsOfExperience());
        e.setLevel(req.getLevel());
        resetReview(e);
        return ExperienceResponse.fromEntity(e);
    }

    public void delete(Long id) {
        experienceRepository.delete(findOwned(id));
    }

    public ExperienceResponse approve(Long id) {
        Experience e = findReviewable(id);
        e.setStatus(Experience.Status.APPROVED);
        e.setRejectionReason(null);
        stampReview(e);
        return ExperienceResponse.fromEntity(e);
    }

    public ExperienceResponse reject(Long id, String reason) {
        Experience e = findReviewable(id);
        e.setStatus(Experience.Status.REJECTED);
        e.setRejectionReason(reason == null || reason.isBlank() ? null : reason.trim());
        stampReview(e);
        return ExperienceResponse.fromEntity(e);
    }

    // ---- helpers ----

    private void stampReview(Experience e) {
        e.setReviewedBy(userRepository.getReferenceById(currentUser.get().id()));
        e.setReviewedAt(LocalDateTime.now());
    }

    private static void resetReview(Experience e) {
        e.setStatus(Experience.Status.PENDING);
        e.setRejectionReason(null);
        e.setReviewedBy(null);
        e.setReviewedAt(null);
    }

    private void requireCompanyAdmin() {
        if (!currentUser.get().isCompanyAdmin()) {
            throw ApiException.forbidden("Only company administrators can review skills");
        }
    }

    /** A PENDING declaration of another user of the caller's company. */
    private Experience findReviewable(Long id) {
        requireCompanyAdmin();
        Experience e = findVisible(id);
        if (e.getUser().getId().equals(currentUser.get().id())) {
            throw ApiException.forbidden("You cannot review your own skill declaration");
        }
        if (e.getStatus() != Experience.Status.PENDING) {
            throw ApiException.conflict("Only pending declarations can be reviewed");
        }
        return e;
    }

    private Experience findVisible(Long id) {
        AuthUser me = currentUser.get();
        Long companyId = currentUser.requireCompanyId();
        Experience e = experienceRepository.findWithUserById(id).orElseThrow(() -> ApiException.notFound("Experience"));
        boolean own = e.getUser().getId().equals(me.id());
        boolean sameCompanyAdmin = me.isCompanyAdmin() && e.getUser().getCompany() != null
                && companyId.equals(e.getUser().getCompany().getId());
        if (!own && !sameCompanyAdmin) {
            throw ApiException.notFound("Experience");
        }
        return e;
    }

    private Experience findOwned(Long id) {
        Experience e = findVisible(id);
        if (!e.getUser().getId().equals(currentUser.get().id())) {
            throw ApiException.forbidden("Only the owner can modify this skill declaration");
        }
        return e;
    }
}
