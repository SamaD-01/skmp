package com.samad.skillMapr_api.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.dto.Skill.SkillRequest;
import com.samad.skillMapr_api.dto.Skill.SkillResponse;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.repositories.ExperienceRepository;
import com.samad.skillMapr_api.repositories.ProjectRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;

import lombok.RequiredArgsConstructor;

/**
 * Global skill catalogue. Interim rule pending decision Q5: readable by everyone, writable only by
 * the Super Administrator so one tenant cannot alter the catalogue shared by all tenants.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SkillService {

    private final SkillRepository skillRepository;
    private final ExperienceRepository experienceRepository;
    private final ProjectRepository projectRepository;

    @Transactional(readOnly = true)
    public List<SkillResponse> list() {
        return skillRepository.findAll(Sort.by("name")).stream().map(SkillResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> byCategory(String category) {
        return skillRepository.findByCategoryIgnoreCase(category).stream().map(SkillResponse::fromEntity).toList();
    }

    public SkillResponse create(SkillRequest request) {
        String name = request.getName().trim();
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A skill with this name already exists");
        }
        return SkillResponse.fromEntity(skillRepository.save(Skill.builder()
                .name(name).description(request.getDescription()).category(request.getCategory()).build()));
    }

    /** Refuses to delete a skill still referenced by user data or projects (no silent cascade). */
    public void delete(Long id) {
        Skill skill = skillRepository.findById(id).orElseThrow(() -> ApiException.notFound("Skill"));
        if (experienceRepository.existsBySkillId(id) || projectRepository.existsByRequiredSkillsId(id)
                || skillRepository.isUsedByUserSkill(id)) {
            throw ApiException.conflict("Skill is in use and cannot be deleted");
        }
        skillRepository.delete(skill);
    }
}
