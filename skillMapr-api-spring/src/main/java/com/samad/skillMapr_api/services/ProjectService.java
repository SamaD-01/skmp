package com.samad.skillMapr_api.services;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.dto.Project.ProjectCreateRequest;
import com.samad.skillMapr_api.dto.Project.ProjectResponse;
import com.samad.skillMapr_api.dto.Project.ProjectUpdateRequest;
import com.samad.skillMapr_api.exceptions.ApiException;
import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.ProjectRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;
import com.samad.skillMapr_api.security.CurrentUser;

import lombok.RequiredArgsConstructor;

/** Company-scoped projects. The company always comes from the authenticated principal. */
@Service
@RequiredArgsConstructor
@Transactional
public class ProjectService {

    private static final Set<String> SORTABLE = Set.of("id", "name", "status", "startDate", "endDate", "createdAt");

    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final CompanyRepository companyRepository;
    private final CurrentUser currentUser;

    public ProjectResponse createProject(ProjectCreateRequest request) {
        Long companyId = currentUser.requireCompanyId();
        Project project = Project.builder()
                .name(request.getName().trim())
                .description(request.getDescription())
                .company(companyRepository.getReferenceById(companyId))
                .requiredSkills(resolveSkills(request.getRequiredSkillIds()))
                .status(request.getStatus() == null ? Project.Status.OPEN : request.getStatus())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        validateDates(project);
        return ProjectResponse.fromEntity(projectRepository.save(project));
    }

    public ProjectResponse updateProject(Long id, ProjectUpdateRequest request) {
        Project project = find(id);
        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw ApiException.badRequest("Project name cannot be blank");
            }
            project.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            project.setDescription(request.getDescription());
        }
        if (request.getRequiredSkillIds() != null) {
            project.setRequiredSkills(resolveSkills(request.getRequiredSkillIds()));
        }
        if (request.getStatus() != null) {
            project.setStatus(request.getStatus());
        }
        if (request.getStartDate() != null) {
            project.setStartDate(request.getStartDate());
        }
        if (request.getEndDate() != null) {
            project.setEndDate(request.getEndDate());
        }
        validateDates(project);
        return ProjectResponse.fromEntity(project);
    }

    public void deleteProject(Long id) {
        projectRepository.delete(find(id));
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(Long id) {
        return ProjectResponse.fromEntity(find(id));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> list(int page, int size, String sortBy, String sortDir) {
        if (!SORTABLE.contains(sortBy)) {
            throw ApiException.badRequest("Unsupported sort field");
        }
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        return projectRepository.findByCompanyId(currentUser.requireCompanyId(),
                PageRequest.of(Math.max(page, 0), UserService.clampSize(size), sort))
                .map(ProjectResponse::fromEntity).getContent();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> searchProjects(String query, int page, int size) {
        return projectRepository.findByCompanyIdAndNameContainingIgnoreCase(currentUser.requireCompanyId(),
                query == null ? "" : query.trim(), PageRequest.of(Math.max(page, 0), UserService.clampSize(size)))
                .map(ProjectResponse::fromEntity).getContent();
    }

    public ProjectResponse addRequiredSkill(Long projectId, Long skillId) {
        Project project = find(projectId);
        Skill skill = skillRepository.findById(skillId).orElseThrow(() -> ApiException.notFound("Skill"));
        if (project.getRequiredSkills().stream().noneMatch(s -> s.getId().equals(skillId))) {
            project.getRequiredSkills().add(skill);
        }
        return ProjectResponse.fromEntity(project);
    }

    public ProjectResponse removeRequiredSkill(Long projectId, Long skillId) {
        Project project = find(projectId);
        project.getRequiredSkills().removeIf(skill -> skill.getId().equals(skillId));
        return ProjectResponse.fromEntity(project);
    }

    private static void validateDates(Project p) {
        if (p.getStartDate() != null && p.getEndDate() != null && p.getEndDate().isBefore(p.getStartDate())) {
            throw ApiException.badRequest("End date must be on or after the start date");
        }
    }

    private Project find(Long id) {
        return projectRepository.findByIdAndCompanyId(id, currentUser.requireCompanyId())
                .orElseThrow(() -> ApiException.notFound("Project"));
    }

    private List<Skill> resolveSkills(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> unique = new HashSet<>(ids);
        List<Skill> skills = skillRepository.findAllById(unique);
        if (skills.size() != unique.size()) {
            throw ApiException.badRequest("One or more required skills do not exist");
        }
        return new ArrayList<>(skills);
    }
}
