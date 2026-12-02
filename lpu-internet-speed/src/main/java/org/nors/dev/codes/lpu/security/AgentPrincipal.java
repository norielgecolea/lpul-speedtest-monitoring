package org.nors.dev.codes.lpu.security;

/** The agent PC authenticated by its X-Agent-Key header. */
public class AgentPrincipal {

    private final Long agentId;
    private final String code;

    public AgentPrincipal(Long agentId, String code) {
        this.agentId = agentId;
        this.code = code;
    }

    public Long getAgentId() {
        return agentId;
    }

    public String getCode() {
        return code;
    }
}
