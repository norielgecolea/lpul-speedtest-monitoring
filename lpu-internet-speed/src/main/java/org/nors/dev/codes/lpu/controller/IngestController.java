package org.nors.dev.codes.lpu.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.nors.dev.codes.lpu.dto.ReportResponse;
import org.nors.dev.codes.lpu.security.AgentPrincipal;
import org.nors.dev.codes.lpu.service.SpeedReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ingest")
public class IngestController {

    private final SpeedReportService speedReportService;

    public IngestController(SpeedReportService speedReportService) {
        this.speedReportService = speedReportService;
    }

    /**
     * Agent PCs post the JSON from {@code speedtest --format=json}.
     * The {@code X-Agent-Key} header selects which PC the result belongs to.
     */
    @PostMapping("/reports")
    public ResponseEntity<ReportResponse> ingest(
            @AuthenticationPrincipal AgentPrincipal agent,
            @RequestBody JsonNode body
    ) {
        if (agent == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Agent key is required");
        }
        return ResponseEntity.ok(speedReportService.ingest(agent.getAgentId(), body));
    }
}
