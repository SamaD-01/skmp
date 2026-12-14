package com.samad.skillMapr_api.dto.Experience;

import com.samad.skillMapr_api.models.Experience;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** The owner is always the authenticated user; it cannot be chosen by the client. */
@Data
public class ExperienceRequest {
    @NotNull
    private Long skillId;

    @Size(max = 2000)
    private String description;

    @NotNull @Min(0) @Max(70)
    private Integer yearsOfExperience;

    @NotNull
    private Experience.Level level;
}
