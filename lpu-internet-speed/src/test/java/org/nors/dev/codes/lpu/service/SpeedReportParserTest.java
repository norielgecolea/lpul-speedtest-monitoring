package org.nors.dev.codes.lpu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class SpeedReportParserTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SpeedReportParser parser = new SpeedReportParser();

    @Test
    void parsesOoklaBytesPerSecond() throws Exception {
        ParsedSpeedTest parsed = parser.parse(objectMapper.readTree("""
                {
                  "timestamp": "2026-12-02T01:00:00Z",
                  "ping": { "jitter": 1.25, "latency": 12.5 },
                  "download": { "bandwidth": 12500000 },
                  "upload": { "bandwidth": 5000000 },
                  "packetLoss": 0,
                  "isp": "PLDT",
                  "interface": { "internalIp": "10.0.0.8", "externalIp": "1.2.3.4" },
                  "server": { "name": "Globe", "location": "Makati", "country": "Philippines" },
                  "result": { "id": "abc", "url": "https://www.speedtest.net/result/c/abc" }
                }
                """));

        assertEquals(100_000_000L, parsed.downloadBps());
        assertEquals(40_000_000L, parsed.uploadBps());
        assertEquals(12.5, parsed.pingMs());
        assertEquals(1.25, parsed.jitterMs());
        assertEquals(0d, parsed.packetLoss());
        assertEquals("PLDT", parsed.isp());
        assertEquals("Globe", parsed.serverName());
        assertEquals("Makati, Philippines", parsed.serverLocation());
        assertEquals("1.2.3.4", parsed.externalIp());
        assertEquals("10.0.0.8", parsed.internalIp());
        assertEquals("abc", parsed.resultId());
        assertEquals("https://www.speedtest.net/result/c/abc", parsed.resultUrl());
    }

    @Test
    void parsesPythonSpeedtestCliBitsPerSecond() throws Exception {
        ParsedSpeedTest parsed = parser.parse(objectMapper.readTree("""
                {
                  "download": 100000000,
                  "upload": 40000000,
                  "ping": 9.5,
                  "timestamp": "2026-12-02T01:00:00Z",
                  "server": { "sponsor": "Converge", "name": "Manila", "country": "PH" },
                  "client": { "ip": "8.8.8.8", "isp": "Converge" }
                }
                """));

        assertEquals(100_000_000L, parsed.downloadBps());
        assertEquals(40_000_000L, parsed.uploadBps());
        assertEquals(9.5, parsed.pingMs());
        assertEquals("Converge", parsed.isp());
        assertEquals("Converge", parsed.serverName());
        assertNull(parsed.jitterMs());
    }

    @Test
    void parsesManualMbpsPayload() throws Exception {
        ParsedSpeedTest parsed = parser.parse(objectMapper.readTree("""
                { "downloadMbps": 50.5, "uploadMbps": 10.25, "pingMs": 8 }
                """));

        assertEquals(50_500_000L, parsed.downloadBps());
        assertEquals(10_250_000L, parsed.uploadBps());
        assertEquals(8d, parsed.pingMs());
    }

    @Test
    void rejectsUnknownShape() throws Exception {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> parser.parse(objectMapper.readTree("{\"ok\":true}"))
        );
        assertEquals(400, ex.getStatusCode().value());
    }
}
