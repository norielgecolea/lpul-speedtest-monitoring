package org.nors.dev.codes.lpu.dto;

import java.time.LocalDate;
import java.util.List;

public record DaySummaryResponse(
        LocalDate date,
        Double downloadMbps,
        Double uploadMbps,
        Double pingMs,
        int reportingAgents,
        int expectedAgents,
        List<String> missingAgentCodes,
        Double spreadMbps,
        List<AgentDayResponse> agents
) {
}
