package org.nors.dev.codes.lpu.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.nors.dev.codes.lpu.dto.AgentRequest;
import org.nors.dev.codes.lpu.dto.AgentResponse;
import org.nors.dev.codes.lpu.dto.AgentSecretResponse;
import org.nors.dev.codes.lpu.dto.AgentUpdateRequest;
import org.nors.dev.codes.lpu.service.AgentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public ResponseEntity<List<AgentResponse>> list() {
        return ResponseEntity.ok(agentService.list());
    }

    @PostMapping
    public ResponseEntity<AgentSecretResponse> create(@Valid @RequestBody AgentRequest request) {
        return ResponseEntity.ok(agentService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AgentResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AgentUpdateRequest request
    ) {
        return ResponseEntity.ok(agentService.update(id, request));
    }

    @PostMapping("/{id}/rotate-key")
    public ResponseEntity<AgentSecretResponse> rotateKey(@PathVariable Long id) {
        return ResponseEntity.ok(agentService.rotateKey(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        agentService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Agent removed"));
    }
}
