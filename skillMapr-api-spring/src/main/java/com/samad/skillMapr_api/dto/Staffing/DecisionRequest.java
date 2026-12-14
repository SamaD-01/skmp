package com.samad.skillMapr_api.dto.Staffing;

import jakarta.validation.constraints.Size;

/** Optional reason recorded with a decision. */
public record DecisionRequest(@Size(max = 500) String reason) {
}
