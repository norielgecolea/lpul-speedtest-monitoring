package org.nors.dev.codes.lpu.controller;

import java.time.LocalDate;
import java.util.List;
import org.nors.dev.codes.lpu.dto.DaySummaryResponse;
import org.nors.dev.codes.lpu.dto.ReportResponse;
import org.nors.dev.codes.lpu.dto.TrendResponse;
import org.nors.dev.codes.lpu.service.SpeedReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final SpeedReportService speedReportService;

    public ReportController(SpeedReportService speedReportService) {
        this.speedReportService = speedReportService;
    }

    @GetMapping("/summary")
    public ResponseEntity<DaySummaryResponse> summary(@RequestParam(required = false) LocalDate date) {
        return ResponseEntity.ok(speedReportService.summary(date));
    }

    @GetMapping("/trend")
    public ResponseEntity<TrendResponse> trend(
            @RequestParam(required = false) LocalDate end,
            @RequestParam(defaultValue = "14") int days
    ) {
        return ResponseEntity.ok(speedReportService.trend(end, days));
    }

    @GetMapping
    public ResponseEntity<List<ReportResponse>> list(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String agentCode,
            @RequestParam(defaultValue = "200") int limit
    ) {
        return ResponseEntity.ok(speedReportService.list(from, to, agentCode, limit));
    }
}
