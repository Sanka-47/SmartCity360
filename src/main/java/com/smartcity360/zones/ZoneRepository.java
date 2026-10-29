package com.smartcity360.zones;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing JPA persistence operations for hierarchical ZoneEntity graphs.
 */
@ApplicationScoped
public class ZoneRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public ZoneRepository() {
    }

    public ZoneRepository(EntityManager em) {
        this.em = em;
    }

    @Transactional
    public ZoneEntity save(ZoneEntity zone) {
        if (zone.getId() == null) {
            em.persist(zone);
            return zone;
        } else {
            return em.merge(zone);
        }
    }

    public List<ZoneEntity> findAll() {
        return em.createQuery("SELECT z FROM ZoneEntity z ORDER BY z.id ASC", ZoneEntity.class)
                .getResultList();
    }

    public List<ZoneEntity> findRootZones() {
        return em.createQuery("SELECT z FROM ZoneEntity z WHERE z.parent IS NULL ORDER BY z.name ASC", ZoneEntity.class)
                .getResultList();
    }

    public Optional<ZoneEntity> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(ZoneEntity.class, id));
    }

    public List<ZoneEntity> findByParentId(Long parentId) {
        if (parentId == null) {
            return findRootZones();
        }
        return em.createQuery("SELECT z FROM ZoneEntity z WHERE z.parent.id = :parentId ORDER BY z.name ASC", ZoneEntity.class)
                .setParameter("parentId", parentId)
                .getResultList();
    }

    public List<ZoneEntity> findByType(ZoneType type) {
        return em.createQuery("SELECT z FROM ZoneEntity z WHERE z.zoneType = :type ORDER BY z.name ASC", ZoneEntity.class)
                .setParameter("type", type)
                .getResultList();
    }

    @Transactional
    public void updatePowerStatus(Long zoneId, boolean powerActive) {
        ZoneEntity entity = em.find(ZoneEntity.class, zoneId);
        if (entity != null) {
            entity.setPowerActive(powerActive);
            em.merge(entity);
        }
    }

    @Transactional
    public boolean deleteById(Long id) {
        ZoneEntity zone = em.find(ZoneEntity.class, id);
        if (zone != null) {
            em.remove(zone);
            return true;
        }
        return false;
    }
}
