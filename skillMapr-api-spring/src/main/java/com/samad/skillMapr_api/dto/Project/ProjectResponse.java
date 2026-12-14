package com.samad.skillMapr_api.dto.Project;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import com.samad.skillMapr_api.dto.Skill.SkillResponse;
import com.samad.skillMapr_api.models.Project;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectResponse {
    private Long id;
    private String name;
    private String description;
    private Long companyId;
    private String companyName;
    private List<SkillResponse> requiredSkills;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;

    public static ProjectResponse fromEntity(Project project) {
        List<SkillResponse> skillResponses = null;
        if (project.getRequiredSkills() != null) {
            skillResponses = project.getRequiredSkills().stream()
                    .map(SkillResponse::fromEntity)
                    .collect(Collectors.toList());
        }

        return ProjectResponse.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .companyId(project.getCompany().getId())
                .companyName(project.getCompany().getName())
                .requiredSkills(skillResponses)
                .status(project.getStatus().name())
                .startDate(project.getStartDate())
                .endDate(project.getEndDate())
                .createdAt(project.getCreatedAt())
                .build();
    }
}