package org.nors.dev.codes.lpu.config;

import javax.sql.DataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Creates the speed-test tables before Hibernate schema validation runs.
 */
@Configuration
public class SchemaMigrationConfig {

    private static final Logger log = LogManager.getLogger(SchemaMigrationConfig.class);

    @Bean
    public SchemaMigrator schemaMigrator(DataSource dataSource) {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id               BIGSERIAL PRIMARY KEY,
                    username         VARCHAR(100) NOT NULL UNIQUE,
                    password_hash    VARCHAR(255) NOT NULL,
                    role             VARCHAR(50)  NOT NULL,
                    active           BOOLEAN      NOT NULL DEFAULT TRUE,
                    session_version  INTEGER      NOT NULL DEFAULT 0,
                    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
                )
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS agents (
                    id               BIGSERIAL PRIMARY KEY,
                    code             VARCHAR(40)  NOT NULL UNIQUE,
                    name             VARCHAR(120) NOT NULL,
                    location         VARCHAR(120),
                    api_key_hash     VARCHAR(64)  NOT NULL UNIQUE,
                    active           BOOLEAN      NOT NULL DEFAULT TRUE,
                    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                    last_reported_at TIMESTAMPTZ
                )
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS speed_reports (
                    id               BIGSERIAL PRIMARY KEY,
                    agent_id         BIGINT       NOT NULL REFERENCES agents (id),
                    tested_at        TIMESTAMPTZ  NOT NULL,
                    received_at      TIMESTAMPTZ  NOT NULL,
                    download_bps     BIGINT       NOT NULL,
                    upload_bps       BIGINT       NOT NULL,
                    ping_ms          DOUBLE PRECISION,
                    jitter_ms        DOUBLE PRECISION,
                    packet_loss      DOUBLE PRECISION,
                    isp              VARCHAR(200),
                    server_name      VARCHAR(200),
                    server_location  VARCHAR(200),
                    external_ip      VARCHAR(64),
                    internal_ip      VARCHAR(64),
                    result_url       VARCHAR(500),
                    result_id        VARCHAR(200),
                    raw_json         TEXT         NOT NULL
                )
                """);
        jdbc.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS uq_speed_reports_agent_result
                    ON speed_reports (agent_id, result_id)
                    WHERE result_id IS NOT NULL
                """);
        jdbc.execute("""
                CREATE INDEX IF NOT EXISTS idx_speed_reports_tested
                    ON speed_reports (tested_at DESC, id DESC)
                """);
        jdbc.execute("""
                CREATE INDEX IF NOT EXISTS idx_speed_reports_agent_tested
                    ON speed_reports (agent_id, tested_at DESC)
                """);
        log.info("Internet speed schema is ready");
        return new SchemaMigrator();
    }

    /** Marker bean so the SessionFactory waits until the tables exist. */
    public static final class SchemaMigrator {
    }
}
