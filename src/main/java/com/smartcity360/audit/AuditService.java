package com.smartcity360.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
public class AuditService {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public AuditLog logAction(String action, String principal, String entityType, String entityId, String status, String details) {
        AuditLog log = new AuditLog(action, principal, entityType, entityId, status, details);
        em.persist(log);
        return log;
    }

    public List<AuditLog> getRecentLogs(int limit) {
        return em.createQuery("SELECT a FROM AuditLog a ORDER BY a.timestamp DESC", AuditLog.class)
                .setMaxResults(limit)
                .getResultList();
    }
}
