package org.nors.dev.codes.lpu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentUpdateRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 120) String location,
        boolean active
) {
}
