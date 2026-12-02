package org.nors.dev.codes.lpu.service;

import java.time.Instant;

/** Fields taken from an Ookla, speedtest-cli, or simplified JSON result. Rates are bits per second. */
record ParsedSpeedTest(
        Instant testedAt,
        long downloadBps,
        long uploadBps,
        Double pingMs,
        Double jitterMs,
        Double packetLoss,
        String isp,
        String serverName,
        String serverLocation,
        String externalIp,
        String internalIp,
        String resultUrl,
        String resultId
) {
}
