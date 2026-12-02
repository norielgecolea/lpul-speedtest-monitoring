package org.nors.dev.codes.lpu.dto;

import java.util.List;

public record AgentTrendResponse(
        String code,
        String name,
        List<Double> downloadMbps
) {
}
