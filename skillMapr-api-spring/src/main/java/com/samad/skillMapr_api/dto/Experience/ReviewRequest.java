package com.samad.skillMapr_api.dto.Experience;

import jakarta.validation.constraints.Size;

/** Optional reason recorded with a rejection (or approval note is ignored). */
public record ReviewRequest(@Size(max = 500) String reason) {
}
