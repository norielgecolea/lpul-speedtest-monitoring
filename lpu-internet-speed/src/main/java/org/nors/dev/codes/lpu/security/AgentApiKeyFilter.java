package org.nors.dev.codes.lpu.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.nors.dev.codes.lpu.dto.ApiError;
import org.nors.dev.codes.lpu.model.Agent;
import org.nors.dev.codes.lpu.repository.AgentRepository;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AgentApiKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Agent-Key";

    private final AgentRepository agentRepository;
    private final ObjectMapper objectMapper;

    public AgentApiKeyFilter(AgentRepository agentRepository, ObjectMapper objectMapper) {
        this.agentRepository = agentRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/ingest/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String supplied = request.getHeader(HEADER);
        if (supplied == null || supplied.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        Agent agent = agentRepository.findByApiKeyHash(ApiKeys.sha256(supplied.trim())).orElse(null);
        if (agent == null || !agent.isActive()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), new ApiError(
                    Instant.now(),
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Unauthorized",
                    "Unknown or inactive agent key",
                    request.getRequestURI()
            ));
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            AgentPrincipal principal = new AgentPrincipal(agent.getId(), agent.getCode());
            var authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_AGENT"))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        filterChain.doFilter(request, response);
    }
}
