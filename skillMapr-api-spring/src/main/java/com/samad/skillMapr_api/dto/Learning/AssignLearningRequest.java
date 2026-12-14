package com.samad.skillMapr_api.dto.Learning;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record AssignLearningRequest(@NotEmpty @Size(max = 200) List<Long> userIds, LocalDate dueDate) {
}
