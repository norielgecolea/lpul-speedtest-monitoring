package org.nors.dev.codes.lpu.dto;

import java.time.Instant;

public record AgentResponse(
        long id,
        String code,
        String name,
        String location,
        boolean active,
        Instant createdAt,
        Instant lastReportedAt
) {
}
