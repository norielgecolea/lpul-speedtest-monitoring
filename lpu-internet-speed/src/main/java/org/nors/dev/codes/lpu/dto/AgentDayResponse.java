package org.nors.dev.codes.lpu.dto;

import java.time.Instant;

public record AgentDayResponse(
        String code,
        String name,
        String location,
        boolean reported,
        Instant testedAt,
        Double downloadMbps,
        Double uploadMbps,
        Double pingMs,
        Double jitterMs,
        int sampleCount,
        String isp,
        String serverName,
        String resultUrl
) {
}
