package com.samad.skillMapr_api.dto.Staffing;

import jakarta.validation.constraints.NotNull;

public record AssignRequest(@NotNull Long userId) {
}
