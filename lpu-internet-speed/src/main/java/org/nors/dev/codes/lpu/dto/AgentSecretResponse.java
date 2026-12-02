package org.nors.dev.codes.lpu.dto;

public record AgentSecretResponse(
        AgentResponse agent,
        String apiKey
) {
}
