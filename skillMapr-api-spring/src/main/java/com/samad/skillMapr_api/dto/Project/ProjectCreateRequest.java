package com.samad.skillMapr_api.dto.Project;

import java.time.LocalDate;
import com.samad.skillMapr_api.models.Project;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProjectCreateRequest {
    @NotBlank(message = "Le nom du projet est requis")
    @Size(min = 2, max = 100, message = "Le nom du projet doit contenir entre 2 et 100 caractères")
    private String name;

    @Size(max = 2000, message = "La description ne doit pas dépasser 2000 caractères")
    private String description;

    private List<Long> requiredSkillIds;

    /** OPEN (default on create), IN_PROGRESS or CLOSED. */
    private Project.Status status;

    private LocalDate startDate;

    private LocalDate endDate;
}