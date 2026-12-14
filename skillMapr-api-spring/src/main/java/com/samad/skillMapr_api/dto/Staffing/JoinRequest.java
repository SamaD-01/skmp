package com.samad.skillMapr_api.dto.Staffing;

import jakarta.validation.constraints.Size;

public record JoinRequest(@Size(max = 1000) String message) {
}
