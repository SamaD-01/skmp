package com.samad.skillMapr_api.services;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.dto.Project.ProjectCreateRequest;
import com.samad.skillMapr_api.dto.Project.ProjectUpdateRequest;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.repositories.ProjectRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;

    public Project createProject(ProjectCreateRequest request, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        Project project = Project.builder()
                .name(request.getName())
                .description(request.getDescription())
                .company(company)
                .build();

        // Ajouter les compétences requises si spécifiées
        if (request.getRequiredSkillIds() != null && !request.getRequiredSkillIds().isEmpty()) {
            List<Skill> requiredSkills = skillRepository.findAllById(request.getRequiredSkillIds());
            project.setRequiredSkills(requiredSkills);
        }

        return projectRepository.save(project);
    }

    public Project updateProject(Long id, ProjectUpdateRequest request, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        Project project = projectRepository.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new RuntimeException("Projet non trouvé ou accès non autorisé"));

        if (request.getName() != null) {
            project.setName(request.getName());
        }
        if (request.getDescription() != null) {
            project.setDescription(request.getDescription());
        }

        // Mettre à jour les compétences requises
        if (request.getRequiredSkillIds() != null) {
            List<Skill> requiredSkills = skillRepository.findAllById(request.getRequiredSkillIds());
            project.setRequiredSkills(requiredSkills);
        }

        return projectRepository.save(project);
    }

    public void deleteProject(Long id, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        Project project = projectRepository.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new RuntimeException("Projet non trouvé ou accès non autorisé"));

        projectRepository.delete(project);
    }

    @Transactional(readOnly = true)
    public Project findById(Long id, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        return projectRepository.findByIdAndCompanyId(id, company.getId())
                .orElseThrow(() -> new RuntimeException("Projet non trouvé ou accès non autorisé"));
    }

    @Transactional(readOnly = true)
    public List<Project> searchProjects(String query, Pageable pageable, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        return projectRepository.findByCompanyIdAndNameContainingIgnoreCase(
                company.getId(), query, pageable).getContent();
    }

    public Project addRequiredSkill(Long projectId, Long skillId, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        Project project = projectRepository.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new RuntimeException("Projet non trouvé ou accès non autorisé"));

        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new RuntimeException("Compétence non trouvée"));

        if (!project.getRequiredSkills().contains(skill)) {
            project.getRequiredSkills().add(skill);
            return projectRepository.save(project);
        }

        return project;
    }

    public Project removeRequiredSkill(Long projectId, Long skillId, Authentication authentication) {
        Company company = (Company) authentication.getPrincipal();
        
        Project project = projectRepository.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new RuntimeException("Projet non trouvé ou accès non autorisé"));

        project.getRequiredSkills().removeIf(skill -> skill.getId().equals(skillId));
        return projectRepository.save(project);
    }
}