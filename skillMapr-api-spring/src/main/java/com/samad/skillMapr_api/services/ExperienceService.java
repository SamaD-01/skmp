package com.samad.skillMapr_api.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

/**
 * Experiences belong to a tenant user. Rules:
 * - the owner reads/writes their own records; the owner is always the authenticated user;
 * - a Company Administrator reads (not edits) records of users in their company;
 * - collaborators never see other collaborators' records (privacy rules pending, Q10);
 * - the Super Administrator has no access to tenant business data here.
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
                ? experienceRepository.findByUserCompanyId(currentUser.requireCompanyId())
                : experienceRepository.findByUserId(me.id());
        return list.stream().map(ExperienceResponse::fromEntity).toList();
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
        return experienceRepository.findByUserId(userId).stream().map(ExperienceResponse::fromEntity).toList();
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
        Experience e = Experience.builder()
                .user(userRepository.getReferenceById(currentUser.get().id()))
                .skill(skillRepository.findById(req.getSkillId()).orElseThrow(() -> ApiException.badRequest("Unknown skill")))
                .description(req.getDescription())
                .yearsOfExperience(req.getYearsOfExperience())
                .level(req.getLevel())
                .build();
        e = experienceRepository.save(e);
        return ExperienceResponse.fromEntity(experienceRepository.findWithUserById(e.getId()).orElseThrow());
    }

    public ExperienceResponse update(Long id, ExperienceRequest req) {
        Experience e = findOwned(id);
        e.setSkill(skillRepository.findById(req.getSkillId()).orElseThrow(() -> ApiException.badRequest("Unknown skill")));
        e.setDescription(req.getDescription());
        e.setYearsOfExperience(req.getYearsOfExperience());
        e.setLevel(req.getLevel());
        return ExperienceResponse.fromEntity(e);
    }

    public void delete(Long id) {
        experienceRepository.delete(findOwned(id));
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
            throw ApiException.forbidden("Only the owner can modify this experience");
        }
        return e;
    }
}
