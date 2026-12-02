package org.nors.dev.codes.lpu.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Accepts the JSON printed by the Ookla {@code speedtest} CLI, the Python {@code speedtest-cli},
 * or a small manual payload with {@code downloadMbps} and {@code uploadMbps}.
 */
@Component
public class SpeedReportParser {

    public ParsedSpeedTest parse(JsonNode body) {
        if (body == null || body.isNull() || !body.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Speed test JSON object is required");
        }
        if (body.has("download") && body.get("download").isObject()) {
            return parseOokla(body);
        }
        if (body.has("downloadMbps") || body.has("download_mbps")) {
            return parseNormalized(body);
        }
        if (body.has("download") && body.get("download").isNumber()) {
            return parsePythonCli(body);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unrecognized speed test result");
    }

    private ParsedSpeedTest parseOokla(JsonNode body) {
        JsonNode download = body.get("download");
        JsonNode upload = body.get("upload");
        JsonNode ping = object(body, "ping");
        JsonNode server = object(body, "server");
        JsonNode network = object(body, "interface");
        JsonNode result = object(body, "result");
        return new ParsedSpeedTest(
                timestamp(body),
                bandwidthToBps(download, "download"),
                bandwidthToBps(upload, "upload"),
                decimal(ping, "latency"),
                decimal(ping, "jitter"),
                decimal(body, "packetLoss"),
                text(body, "isp"),
                firstText(server, "name", "host"),
                joinLocation(server),
                text(network, "externalIp"),
                text(network, "internalIp"),
                text(result, "url"),
                text(result, "id")
        );
    }

    private ParsedSpeedTest parsePythonCli(JsonNode body) {
        JsonNode server = object(body, "server");
        JsonNode client = object(body, "client");
        return new ParsedSpeedTest(
                timestamp(body),
                bits(body, "download", "download"),
                bits(body, "upload", "upload"),
                decimal(body, "ping"),
                null,
                decimal(body, "packetLoss"),
                text(client, "isp"),
                firstText(server, "sponsor", "name", "host"),
                joinLocation(server),
                text(client, "ip"),
                null,
                firstText(body, "share", "resultUrl"),
                null
        );
    }

    private ParsedSpeedTest parseNormalized(JsonNode body) {
        return new ParsedSpeedTest(
                timestamp(body, "testedAt", "tested_at", "timestamp"),
                mbpsToBps(body, "downloadMbps", "download_mbps", "download"),
                mbpsToBps(body, "uploadMbps", "upload_mbps", "upload"),
                firstDecimal(body, "pingMs", "ping_ms", "ping"),
                firstDecimal(body, "jitterMs", "jitter_ms", "jitter"),
                firstDecimal(body, "packetLoss", "packet_loss"),
                firstText(body, "isp"),
                firstText(body, "serverName", "server_name"),
                firstText(body, "serverLocation", "server_location"),
                firstText(body, "externalIp", "external_ip"),
                firstText(body, "internalIp", "internal_ip"),
                firstText(body, "resultUrl", "result_url"),
                firstText(body, "resultId", "result_id")
        );
    }

    /** Ookla {@code bandwidth} is bytes per second. */
    private static long bandwidthToBps(JsonNode node, String label) {
        Double bandwidth = decimal(node, "bandwidth");
        if (bandwidth == null || bandwidth < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Speed test result is missing " + label + " bandwidth"
            );
        }
        return Math.round(bandwidth * 8d);
    }

    private static long bits(JsonNode node, String field, String label) {
        Double value = decimal(node, field);
        if (value == null || value < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Speed test result is missing " + label);
        }
        return Math.round(value);
    }

    private static long mbpsToBps(JsonNode node, String camel, String snake, String label) {
        Double mbps = decimal(node, camel);
        if (mbps == null) {
            mbps = decimal(node, snake);
        }
        if (mbps == null || mbps < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Speed test result is missing " + label);
        }
        return Math.round(mbps * 1_000_000d);
    }

    private static Instant timestamp(JsonNode node, String... fields) {
        String raw = fields.length == 0 ? text(node, "timestamp") : firstText(node, fields);
        if (raw == null) {
            return Instant.now();
        }
        try {
            return Instant.parse(raw);
        } catch (DateTimeParseException ex) {
            return Instant.now();
        }
    }

    private static String joinLocation(JsonNode server) {
        String location = text(server, "location");
        String country = text(server, "country");
        if (location == null) {
            return country;
        }
        if (country == null || location.toLowerCase().contains(country.toLowerCase())) {
            return location;
        }
        return location + ", " + country;
    }

    private static JsonNode object(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode child = node.get(field);
        return child != null && child.isObject() ? child : null;
    }

    private static String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return null;
        }
        String value = child.asText().trim();
        if (value.isEmpty() || "null".equalsIgnoreCase(value)) {
            return null;
        }
        return value;
    }

    private static String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Double decimal(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode child = node.get(field);
        if (child == null || child.isNull() || !child.isNumber()) {
            return null;
        }
        return child.asDouble();
    }

    private static Double firstDecimal(JsonNode node, String... fields) {
        for (String field : fields) {
            Double value = decimal(node, field);
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}
