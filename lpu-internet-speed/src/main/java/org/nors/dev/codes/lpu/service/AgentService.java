package org.nors.dev.codes.lpu.service;

import java.time.Instant;
import java.util.List;
import org.nors.dev.codes.lpu.dto.AgentRequest;
import org.nors.dev.codes.lpu.dto.AgentResponse;
import org.nors.dev.codes.lpu.dto.AgentSecretResponse;
import org.nors.dev.codes.lpu.dto.AgentUpdateRequest;
import org.nors.dev.codes.lpu.model.Agent;
import org.nors.dev.codes.lpu.repository.AgentRepository;
import org.nors.dev.codes.lpu.repository.SpeedReportRepository;
import org.nors.dev.codes.lpu.security.ApiKeys;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AgentService {

    private final AgentRepository agentRepository;
    private final SpeedReportRepository reportRepository;

    public AgentService(AgentRepository agentRepository, SpeedReportRepository reportRepository) {
        this.agentRepository = agentRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public List<AgentResponse> list() {
        return agentRepository.findAllOrdered().stream().map(AgentService::toResponse).toList();
    }

    @Transactional
    public AgentSecretResponse create(AgentRequest request) {
        String code = normalizeCode(request.code());
        if (agentRepository.findByCode(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Agent code already exists");
        }
        String apiKey = ApiKeys.generate();
        Agent agent = new Agent();
        agent.setCode(code);
        agent.setName(request.name().trim());
        agent.setLocation(blankToNull(request.location()));
        agent.setApiKeyHash(ApiKeys.sha256(apiKey));
        agent.setActive(true);
        agent.setCreatedAt(Instant.now());
        agent.setUpdatedAt(Instant.now());
        agentRepository.save(agent);
        return new AgentSecretResponse(toResponse(agent), apiKey);
    }

    @Transactional
    public AgentResponse update(Long id, AgentUpdateRequest request) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));
        agent.setName(request.name().trim());
        agent.setLocation(blankToNull(request.location()));
        agent.setActive(request.active());
        agent.setUpdatedAt(Instant.now());
        agentRepository.save(agent);
        return toResponse(agent);
    }

    @Transactional
    public void delete(Long id) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));
        reportRepository.deleteByAgentId(id);
        agentRepository.delete(agent);
    }

    @Transactional
    public AgentSecretResponse rotateKey(Long id) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));
        String apiKey = ApiKeys.generate();
        agent.setApiKeyHash(ApiKeys.sha256(apiKey));
        agent.setUpdatedAt(Instant.now());
        agentRepository.save(agent);
        return new AgentSecretResponse(toResponse(agent), apiKey);
    }

    static AgentResponse toResponse(Agent agent) {
        return new AgentResponse(
                agent.getId(),
                agent.getCode(),
                agent.getName(),
                agent.getLocation(),
                agent.isActive(),
                agent.getCreatedAt(),
                agent.getLastReportedAt()
        );
    }

    static String normalizeCode(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase().replace(' ', '-');
        if (!normalized.matches("[A-Z0-9][A-Z0-9_-]{1,39}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Agent code must be 2-40 letters, numbers, dashes, or underscores"
            );
        }
        return normalized;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
