package com.samad.skillMapr_api.dto.Learning;

import jakarta.validation.constraints.NotNull;

public record StepProgressRequest(@NotNull Boolean done) {
}
