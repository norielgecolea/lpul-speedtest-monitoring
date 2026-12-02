package org.nors.dev.codes.lpu.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.nors.dev.codes.lpu.model.SpeedReport;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class SpeedReportRepository {

    private final SessionFactory sessionFactory;

    public SpeedReportRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    private Session currentSession() {
        return sessionFactory.getCurrentSession();
    }

    @Transactional(readOnly = true)
    public Optional<SpeedReport> findById(Long id) {
        return currentSession()
                .createQuery("""
                        FROM SpeedReport r
                        JOIN FETCH r.agent
                        WHERE r.id = :id
                        """, SpeedReport.class)
                .setParameter("id", id)
                .uniqueResultOptional();
    }

    @Transactional(readOnly = true)
    public Optional<SpeedReport> findByAgentAndResultId(Long agentId, String resultId) {
        return currentSession()
                .createQuery("""
                        FROM SpeedReport r
                        JOIN FETCH r.agent
                        WHERE r.agent.id = :agentId AND r.resultId = :resultId
                        """, SpeedReport.class)
                .setParameter("agentId", agentId)
                .setParameter("resultId", resultId)
                .setMaxResults(1)
                .uniqueResultOptional();
    }

    @Transactional(readOnly = true)
    public List<SpeedReport> findTestedBetween(Instant from, Instant to, String agentCode, int limit) {
        String hql = """
                FROM SpeedReport r
                JOIN FETCH r.agent a
                WHERE r.testedAt >= :from AND r.testedAt < :to
                """;
        if (agentCode != null && !agentCode.isBlank()) {
            hql += " AND a.code = :code";
        }
        hql += " ORDER BY r.testedAt DESC, r.id DESC";
        var query = currentSession()
                .createQuery(hql, SpeedReport.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .setMaxResults(limit);
        if (agentCode != null && !agentCode.isBlank()) {
            query.setParameter("code", agentCode.trim().toUpperCase());
        }
        return query.getResultList();
    }

    @Transactional
    public void persist(SpeedReport report) {
        Session session = currentSession();
        session.persist(report);
        session.flush();
    }

    @Transactional
    public void deleteByAgentId(Long agentId) {
        currentSession()
                .createMutationQuery("delete from SpeedReport r where r.agent.id = :agentId")
                .setParameter("agentId", agentId)
                .executeUpdate();
    }
}
