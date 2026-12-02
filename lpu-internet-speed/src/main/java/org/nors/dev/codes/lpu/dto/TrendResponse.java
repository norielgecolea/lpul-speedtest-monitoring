package org.nors.dev.codes.lpu.dto;

import java.time.LocalDate;
import java.util.List;

public record TrendResponse(
        List<LocalDate> dates,
        List<Double> consolidatedDownloadMbps,
        List<AgentTrendResponse> agents
) {
}
