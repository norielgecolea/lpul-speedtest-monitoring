package org.nors.dev.codes.lpu.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One speed test posted by an agent PC. Rates are stored in bits per second. */
@Entity
@Table(name = "speed_reports")
public class SpeedReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(name = "tested_at", nullable = false)
    private Instant testedAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "download_bps", nullable = false)
    private long downloadBps;

    @Column(name = "upload_bps", nullable = false)
    private long uploadBps;

    @Column(name = "ping_ms")
    private Double pingMs;

    @Column(name = "jitter_ms")
    private Double jitterMs;

    @Column(name = "packet_loss")
    private Double packetLoss;

    @Column(length = 200)
    private String isp;

    @Column(name = "server_name", length = 200)
    private String serverName;

    @Column(name = "server_location", length = 200)
    private String serverLocation;

    @Column(name = "external_ip", length = 64)
    private String externalIp;

    @Column(name = "internal_ip", length = 64)
    private String internalIp;

    @Column(name = "result_url", length = 500)
    private String resultUrl;

    @Column(name = "result_id", length = 200)
    private String resultId;

    @Column(name = "raw_json", nullable = false, columnDefinition = "text")
    private String rawJson;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Agent getAgent() {
        return agent;
    }

    public void setAgent(Agent agent) {
        this.agent = agent;
    }

    public Instant getTestedAt() {
        return testedAt;
    }

    public void setTestedAt(Instant testedAt) {
        this.testedAt = testedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public long getDownloadBps() {
        return downloadBps;
    }

    public void setDownloadBps(long downloadBps) {
        this.downloadBps = downloadBps;
    }

    public long getUploadBps() {
        return uploadBps;
    }

    public void setUploadBps(long uploadBps) {
        this.uploadBps = uploadBps;
    }

    public Double getPingMs() {
        return pingMs;
    }

    public void setPingMs(Double pingMs) {
        this.pingMs = pingMs;
    }

    public Double getJitterMs() {
        return jitterMs;
    }

    public void setJitterMs(Double jitterMs) {
        this.jitterMs = jitterMs;
    }

    public Double getPacketLoss() {
        return packetLoss;
    }

    public void setPacketLoss(Double packetLoss) {
        this.packetLoss = packetLoss;
    }

    public String getIsp() {
        return isp;
    }

    public void setIsp(String isp) {
        this.isp = isp;
    }

    public String getServerName() {
        return serverName;
    }

    public void setServerName(String serverName) {
        this.serverName = serverName;
    }

    public String getServerLocation() {
        return serverLocation;
    }

    public void setServerLocation(String serverLocation) {
        this.serverLocation = serverLocation;
    }

    public String getExternalIp() {
        return externalIp;
    }

    public void setExternalIp(String externalIp) {
        this.externalIp = externalIp;
    }

    public String getInternalIp() {
        return internalIp;
    }

    public void setInternalIp(String internalIp) {
        this.internalIp = internalIp;
    }

    public String getResultUrl() {
        return resultUrl;
    }

    public void setResultUrl(String resultUrl) {
        this.resultUrl = resultUrl;
    }

    public String getResultId() {
        return resultId;
    }

    public void setResultId(String resultId) {
        this.resultId = resultId;
    }

    public String getRawJson() {
        return rawJson;
    }

    public void setRawJson(String rawJson) {
        this.rawJson = rawJson;
    }
}
