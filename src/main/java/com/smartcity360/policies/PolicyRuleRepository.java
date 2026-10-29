package com.smartcity360.policies;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Feature E: Repository providing JPA persistence operations for PolicyRuleEntity in MySQL.
 */
@ApplicationScoped
public class PolicyRuleRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public PolicyRuleRepository() {
    }

    public PolicyRuleRepository(EntityManager em) {
        this.em = em;
    }

    @Transactional
    public PolicyRuleEntity save(PolicyRuleEntity entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            return entity;
        } else {
            return em.merge(entity);
        }
    }

    public List<PolicyRuleEntity> findAll() {
        return em.createQuery("SELECT r FROM PolicyRuleEntity r ORDER BY r.id ASC", PolicyRuleEntity.class)
                .getResultList();
    }

    public Optional<PolicyRuleEntity> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(PolicyRuleEntity.class, id));
    }

    public Optional<PolicyRuleEntity> findByRuleName(String ruleName) {
        if (ruleName == null || ruleName.isBlank()) {
            return Optional.empty();
        }
        return em.createQuery("SELECT r FROM PolicyRuleEntity r WHERE r.ruleName = :name", PolicyRuleEntity.class)
                .setParameter("name", ruleName.trim())
                .getResultStream()
                .findFirst();
    }

    @Transactional
    public boolean deleteById(Long id) {
        PolicyRuleEntity entity = em.find(PolicyRuleEntity.class, id);
        if (entity != null) {
            em.remove(entity);
            return true;
        }
        return false;
    }

    public long count() {
        return em.createQuery("SELECT COUNT(r) FROM PolicyRuleEntity r", Long.class)
                .getSingleResult();
    }
}
