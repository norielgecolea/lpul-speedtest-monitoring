package org.nors.dev.codes.lpu.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.nors.dev.codes.lpu.dto.AgentDayResponse;
import org.nors.dev.codes.lpu.dto.AgentTrendResponse;
import org.nors.dev.codes.lpu.dto.DaySummaryResponse;
import org.nors.dev.codes.lpu.dto.ReportResponse;
import org.nors.dev.codes.lpu.dto.TrendResponse;
import org.nors.dev.codes.lpu.model.Agent;
import org.nors.dev.codes.lpu.model.SpeedReport;
import org.nors.dev.codes.lpu.repository.AgentRepository;
import org.nors.dev.codes.lpu.repository.SpeedReportRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SpeedReportService {

    private static final Logger log = LogManager.getLogger(SpeedReportService.class);
    private static final int MAX_RAW_CHARS = 200_000;

    private final SpeedReportRepository reportRepository;
    private final AgentRepository agentRepository;
    private final SpeedReportParser parser;
    private final ObjectMapper objectMapper;
    private final ZoneId zone;

    public SpeedReportService(
            SpeedReportRepository reportRepository,
            AgentRepository agentRepository,
            SpeedReportParser parser,
            ObjectMapper objectMapper,
            @Value("${app.zone:Asia/Manila}") String zoneId
    ) {
        this.reportRepository = reportRepository;
        this.agentRepository = agentRepository;
        this.parser = parser;
        this.objectMapper = objectMapper;
        this.zone = ZoneId.of(zoneId);
    }

    @Transactional
    public ReportResponse ingest(Long agentId, JsonNode body) {
        String raw = writeRaw(body);
        if (raw.length() > MAX_RAW_CHARS) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Speed test payload is too large");
        }
        ParsedSpeedTest parsed = parser.parse(body);
        String resultId = cut(parsed.resultId(), 200);
        if (resultId != null) {
            var existing = reportRepository.findByAgentAndResultId(agentId, resultId);
            if (existing.isPresent()) {
                return toReport(existing.get());
            }
        }

        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown agent"));
        Instant now = Instant.now();
        SpeedReport report = new SpeedReport();
        report.setAgent(agent);
        report.setTestedAt(parsed.testedAt() != null ? parsed.testedAt() : now);
        report.setReceivedAt(now);
        report.setDownloadBps(parsed.downloadBps());
        report.setUploadBps(parsed.uploadBps());
        report.setPingMs(parsed.pingMs());
        report.setJitterMs(parsed.jitterMs());
        report.setPacketLoss(parsed.packetLoss());
        report.setIsp(cut(parsed.isp(), 200));
        report.setServerName(cut(parsed.serverName(), 200));
        report.setServerLocation(cut(parsed.serverLocation(), 200));
        report.setExternalIp(cut(parsed.externalIp(), 64));
        report.setInternalIp(cut(parsed.internalIp(), 64));
        report.setResultUrl(cut(parsed.resultUrl(), 500));
        report.setResultId(resultId);
        report.setRawJson(raw);
        try {
            reportRepository.persist(report);
        } catch (DataIntegrityViolationException ex) {
            if (resultId == null) {
                throw ex;
            }
            return reportRepository.findByAgentAndResultId(agentId, resultId)
                    .map(SpeedReportService::toReport)
                    .orElseThrow(() -> ex);
        }

        if (agent.getLastReportedAt() == null || report.getTestedAt().isAfter(agent.getLastReportedAt())) {
            agent.setLastReportedAt(report.getTestedAt());
        }
        agent.setUpdatedAt(now);
        agentRepository.save(agent);

        log.info(
                "Stored speed report for {} download={} Mbps upload={} Mbps",
                agent.getCode(),
                formatMbps(report.getDownloadBps()),
                formatMbps(report.getUploadBps())
        );
        return toReport(report);
    }

    @Transactional(readOnly = true)
    public DaySummaryResponse summary(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(zone);
        List<SpeedReport> reports = reportsFor(day, day, null, 5_000);
        List<Agent> agents = agentRepository.findAllOrdered().stream().filter(Agent::isActive).toList();

        Map<Long, SpeedReport> latest = new HashMap<>();
        Map<Long, Integer> counts = new HashMap<>();
        for (SpeedReport report : reports) {
            Long agentId = report.getAgent().getId();
            latest.putIfAbsent(agentId, report);
            counts.merge(agentId, 1, Integer::sum);
        }

        List<AgentDayResponse> rows = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<Double> downloads = new ArrayList<>();
        List<Double> uploads = new ArrayList<>();
        List<Double> pings = new ArrayList<>();
        for (Agent agent : agents) {
            SpeedReport report = latest.get(agent.getId());
            if (report == null) {
                missing.add(agent.getCode());
                rows.add(new AgentDayResponse(
                        agent.getCode(),
                        agent.getName(),
                        agent.getLocation(),
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0,
                        null,
                        null,
                        null
                ));
                continue;
            }
            double download = mbps(report.getDownloadBps());
            double upload = mbps(report.getUploadBps());
            downloads.add(download);
            uploads.add(upload);
            if (report.getPingMs() != null) {
                pings.add(report.getPingMs());
            }
            rows.add(new AgentDayResponse(
                    agent.getCode(),
                    agent.getName(),
                    agent.getLocation(),
                    true,
                    report.getTestedAt(),
                    download,
                    upload,
                    report.getPingMs(),
                    report.getJitterMs(),
                    counts.getOrDefault(agent.getId(), 1),
                    report.getIsp(),
                    report.getServerName(),
                    report.getResultUrl()
            ));
        }

        Double spread = null;
        if (downloads.size() >= 2) {
            spread = downloads.stream().max(Double::compare).orElseThrow()
                    - downloads.stream().min(Double::compare).orElseThrow();
        }
        return new DaySummaryResponse(
                day,
                average(downloads),
                average(uploads),
                average(pings),
                downloads.size(),
                agents.size(),
                missing,
                spread,
                rows
        );
    }

    @Transactional(readOnly = true)
    public TrendResponse trend(LocalDate end, int days) {
        int window = Math.min(Math.max(days, 1), 90);
        LocalDate last = end != null ? end : LocalDate.now(zone);
        LocalDate first = last.minusDays(window - 1L);
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate cursor = first; !cursor.isAfter(last); cursor = cursor.plusDays(1)) {
            dates.add(cursor);
        }

        List<SpeedReport> reports = reportsFor(first, last, null, 10_000);
        Map<Long, Map<LocalDate, SpeedReport>> latest = new HashMap<>();
        for (SpeedReport report : reports) {
            LocalDate day = report.getTestedAt().atZone(zone).toLocalDate();
            latest.computeIfAbsent(report.getAgent().getId(), ignored -> new HashMap<>())
                    .putIfAbsent(day, report);
        }

        List<Agent> agents = agentRepository.findAllOrdered().stream()
                .filter(Agent::isActive)
                .sorted(Comparator.comparing(Agent::getCode))
                .toList();
        List<AgentTrendResponse> series = new ArrayList<>();
        List<Double> consolidated = new ArrayList<>();
        for (int index = 0; index < dates.size(); index++) {
            consolidated.add(null);
        }
        List<List<Double>> perDay = new ArrayList<>();
        for (int index = 0; index < dates.size(); index++) {
            perDay.add(new ArrayList<>());
        }

        for (Agent agent : agents) {
            Map<LocalDate, SpeedReport> byDay = latest.getOrDefault(agent.getId(), Map.of());
            List<Double> points = new ArrayList<>();
            for (int index = 0; index < dates.size(); index++) {
                SpeedReport report = byDay.get(dates.get(index));
                if (report == null) {
                    points.add(null);
                    continue;
                }
                double download = mbps(report.getDownloadBps());
                points.add(download);
                perDay.get(index).add(download);
            }
            series.add(new AgentTrendResponse(agent.getCode(), agent.getName(), points));
        }
        for (int index = 0; index < dates.size(); index++) {
            consolidated.set(index, average(perDay.get(index)));
        }
        return new TrendResponse(dates, consolidated, series);
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> list(LocalDate from, LocalDate to, String agentCode, int limit) {
        LocalDate end = to != null ? to : LocalDate.now(zone);
        LocalDate start = from != null ? from : end.minusDays(6);
        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "From date is after to date");
        }
        int capped = Math.min(Math.max(limit, 1), 500);
        return reportsFor(start, end, agentCode, capped).stream().map(SpeedReportService::toReport).toList();
    }

    private List<SpeedReport> reportsFor(LocalDate start, LocalDate end, String agentCode, int limit) {
        Instant from = start.atStartOfDay(zone).toInstant();
        Instant to = end.plusDays(1).atStartOfDay(zone).toInstant();
        return reportRepository.findTestedBetween(from, to, agentCode, limit);
    }

    private String writeRaw(JsonNode body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Speed test JSON object is required");
        }
    }

    private static ReportResponse toReport(SpeedReport report) {
        Agent agent = report.getAgent();
        return new ReportResponse(
                report.getId(),
                agent.getCode(),
                agent.getName(),
                agent.getLocation(),
                report.getTestedAt(),
                report.getReceivedAt(),
                mbps(report.getDownloadBps()),
                mbps(report.getUploadBps()),
                report.getPingMs(),
                report.getJitterMs(),
                report.getPacketLoss(),
                report.getIsp(),
                report.getServerName(),
                report.getServerLocation(),
                report.getExternalIp(),
                report.getResultUrl()
        );
    }

    static double mbps(long bps) {
        return bps / 1_000_000d;
    }

    private static String formatMbps(long bps) {
        return String.format(Locale.US, "%.1f", mbps(bps));
    }

    private static Double average(List<Double> values) {
        double sum = 0;
        int count = 0;
        for (Double value : values) {
            if (value == null) {
                continue;
            }
            sum += value;
            count++;
        }
        return count == 0 ? null : sum / count;
    }

    private static String cut(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }
}
