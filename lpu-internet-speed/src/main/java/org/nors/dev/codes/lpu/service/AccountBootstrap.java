package org.nors.dev.codes.lpu.service;

import java.time.Instant;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.nors.dev.codes.lpu.config.SeedProperties;
import org.nors.dev.codes.lpu.model.Agent;
import org.nors.dev.codes.lpu.model.Role;
import org.nors.dev.codes.lpu.model.User;
import org.nors.dev.codes.lpu.repository.AgentRepository;
import org.nors.dev.codes.lpu.repository.UserRepository;
import org.nors.dev.codes.lpu.security.ApiKeys;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the admin account and the three agent PCs the first time the database is empty. */
@Component
public class AccountBootstrap implements ApplicationRunner {

    private static final Logger log = LogManager.getLogger(AccountBootstrap.class);

    private final UserRepository userRepository;
    private final AgentRepository agentRepository;
    private final PasswordEncoder passwordEncoder;
    private final SeedProperties seedProperties;

    public AccountBootstrap(
            UserRepository userRepository,
            AgentRepository agentRepository,
            PasswordEncoder passwordEncoder,
            SeedProperties seedProperties
    ) {
        this.userRepository = userRepository;
        this.agentRepository = agentRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedProperties = seedProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAdmin();
        seedAgents();
    }

    private void seedAdmin() {
        String username = seedProperties.getAdminUsername() == null
                ? "admin"
                : seedProperties.getAdminUsername().trim();
        if (username.isEmpty() || userRepository.findByUsername(username).isPresent()) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(seedProperties.getAdminPassword()));
        user.setRole(Role.ADMIN);
        user.setActive(true);
        user.setSessionVersion(0);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        log.warn("Created admin user '{}'. Change this password after signing in.", username);
    }

    private void seedAgents() {
        for (SeedProperties.AgentSeed seed : seedProperties.getAgents()) {
            if (seed.getCode() == null || seed.getCode().isBlank()) {
                continue;
            }
            String code = AgentService.normalizeCode(seed.getCode());
            if (agentRepository.findByCode(code).isPresent()) {
                continue;
            }
            if (seed.getApiKey() == null || seed.getApiKey().isBlank()) {
                log.warn("Skipped agent {} because no API key was configured.", code);
                continue;
            }
            Agent agent = new Agent();
            agent.setCode(code);
            agent.setName(seed.getName() == null || seed.getName().isBlank() ? code : seed.getName().trim());
            agent.setLocation(seed.getLocation() == null || seed.getLocation().isBlank() ? null : seed.getLocation().trim());
            agent.setApiKeyHash(ApiKeys.sha256(seed.getApiKey().trim()));
            agent.setActive(true);
            agent.setCreatedAt(Instant.now());
            agent.setUpdatedAt(Instant.now());
            agentRepository.save(agent);
            if (seed.getApiKey().startsWith("dev-agent-")) {
                log.warn("Agent {} is using a development API key. Set a private key before production.", code);
            } else {
                log.info("Seeded agent {}", code);
            }
        }
    }
}
