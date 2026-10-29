package com.smartcity360.streetlights;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing JPA persistence operations for StreetLightEntity records in MySQL.
 */
@ApplicationScoped
public class StreetLightRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public StreetLightRepository() {
    }

    public StreetLightRepository(EntityManager em) {
        this.em = em;
    }

    @Transactional
    public StreetLightEntity save(StreetLightEntity entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            return entity;
        } else {
            return em.merge(entity);
        }
    }

    public List<StreetLightEntity> findAll() {
        return em.createQuery("SELECT s FROM StreetLightEntity s ORDER BY s.id ASC", StreetLightEntity.class)
                .getResultList();
    }

    public Optional<StreetLightEntity> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(StreetLightEntity.class, id));
    }

    public Optional<StreetLightEntity> findByPoleCode(String poleCode) {
        return em.createQuery("SELECT s FROM StreetLightEntity s WHERE s.poleCode = :code", StreetLightEntity.class)
                .setParameter("code", poleCode)
                .getResultStream()
                .findFirst();
    }

    public List<StreetLightEntity> findByModelKey(String modelKey) {
        return em.createQuery("SELECT s FROM StreetLightEntity s WHERE s.modelKey = :model ORDER BY s.id ASC", StreetLightEntity.class)
                .setParameter("model", modelKey)
                .getResultList();
    }

    public List<StreetLightEntity> findByStatus(String status) {
        return em.createQuery("SELECT s FROM StreetLightEntity s WHERE s.status = :status ORDER BY s.id ASC", StreetLightEntity.class)
                .setParameter("status", status)
                .getResultList();
    }

    @Transactional
    public void updateBrightnessAndStatus(Long id, int brightness, String status) {
        StreetLightEntity entity = em.find(StreetLightEntity.class, id);
        if (entity != null) {
            entity.setCurrentBrightness(brightness);
            entity.setStatus(status);
            em.merge(entity);
        }
    }

    @Transactional
    public boolean deleteById(Long id) {
        StreetLightEntity entity = em.find(StreetLightEntity.class, id);
        if (entity != null) {
            em.remove(entity);
            return true;
        }
        return false;
    }

    public long count() {
        return em.createQuery("SELECT COUNT(s) FROM StreetLightEntity s", Long.class)
                .getSingleResult();
    }
}
