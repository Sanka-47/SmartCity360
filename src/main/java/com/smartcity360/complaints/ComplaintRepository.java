package com.smartcity360.complaints;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing JPA persistence operations for ComplaintEntity records in MySQL.
 */
@ApplicationScoped
public class ComplaintRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public ComplaintRepository() {
    }

    public ComplaintRepository(EntityManager em) {
        this.em = em;
    }

    @Transactional
    public ComplaintEntity save(ComplaintEntity complaint) {
        if (complaint.getId() == null) {
            em.persist(complaint);
            return complaint;
        } else {
            return em.merge(complaint);
        }
    }

    public List<ComplaintEntity> findAll() {
        return em.createQuery("SELECT c FROM ComplaintEntity c ORDER BY c.createdAt DESC", ComplaintEntity.class)
                .getResultList();
    }

    public Optional<ComplaintEntity> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(ComplaintEntity.class, id));
    }

    public List<ComplaintEntity> findBySeverity(String severity) {
        return em.createQuery("SELECT c FROM ComplaintEntity c WHERE LOWER(c.severityLevel) = LOWER(:sev) ORDER BY c.createdAt DESC", ComplaintEntity.class)
                .setParameter("sev", severity)
                .getResultList();
    }

    public List<ComplaintEntity> findByStatus(String status) {
        return em.createQuery("SELECT c FROM ComplaintEntity c WHERE LOWER(c.status) = LOWER(:status) ORDER BY c.createdAt DESC", ComplaintEntity.class)
                .setParameter("status", status)
                .getResultList();
    }

    public List<ComplaintEntity> findByHandler(String handler) {
        return em.createQuery("SELECT c FROM ComplaintEntity c WHERE LOWER(c.currentHandler) = LOWER(:handler) ORDER BY c.createdAt DESC", ComplaintEntity.class)
                .setParameter("handler", handler)
                .getResultList();
    }

    @Transactional
    public boolean deleteById(Long id) {
        ComplaintEntity complaint = em.find(ComplaintEntity.class, id);
        if (complaint != null) {
            em.remove(complaint);
            return true;
        }
        return false;
    }

    public long count() {
        return em.createQuery("SELECT COUNT(c) FROM ComplaintEntity c", Long.class)
                .getSingleResult();
    }
}
