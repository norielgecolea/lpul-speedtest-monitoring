package org.nors.dev.codes.lpu.repository;

import java.util.List;
import java.util.Optional;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.nors.dev.codes.lpu.model.Agent;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AgentRepository {

    private final SessionFactory sessionFactory;

    public AgentRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    private Session currentSession() {
        return sessionFactory.getCurrentSession();
    }

    @Transactional(readOnly = true)
    public Optional<Agent> findById(Long id) {
        return Optional.ofNullable(currentSession().find(Agent.class, id));
    }

    @Transactional(readOnly = true)
    public Optional<Agent> findByCode(String code) {
        return currentSession()
                .createQuery("FROM Agent a WHERE a.code = :code", Agent.class)
                .setParameter("code", code)
                .uniqueResultOptional();
    }

    @Transactional(readOnly = true)
    public Optional<Agent> findByApiKeyHash(String apiKeyHash) {
        return currentSession()
                .createQuery("FROM Agent a WHERE a.apiKeyHash = :hash", Agent.class)
                .setParameter("hash", apiKeyHash)
                .uniqueResultOptional();
    }

    @Transactional(readOnly = true)
    public List<Agent> findAllOrdered() {
        return currentSession()
                .createQuery("FROM Agent a ORDER BY a.code ASC", Agent.class)
                .getResultList();
    }

    @Transactional
    public void delete(Agent agent) {
        Session session = currentSession();
        session.remove(agent);
        session.flush();
    }

    @Transactional
    public void save(Agent agent) {
        Session session = currentSession();
        if (agent.getId() == null) {
            session.persist(agent);
        } else {
            session.merge(agent);
        }
        session.flush();
    }
}
