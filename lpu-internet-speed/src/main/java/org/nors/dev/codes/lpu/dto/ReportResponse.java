package org.nors.dev.codes.lpu.dto;

import java.time.Instant;

public record ReportResponse(
        long id,
        String agentCode,
        String agentName,
        String location,
        Instant testedAt,
        Instant receivedAt,
        double downloadMbps,
        double uploadMbps,
        Double pingMs,
        Double jitterMs,
        Double packetLoss,
        String isp,
        String serverName,
        String serverLocation,
        String externalIp,
        String resultUrl
) {
}
