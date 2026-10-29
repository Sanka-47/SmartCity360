package com.smartcity360.zones;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing persistence operations for Smart Zones.
 */
@ApplicationScoped
public class SmartZoneRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public List<SmartZone> findAll() {
        return em.createQuery("SELECT z FROM SmartZone z ORDER BY z.name ASC", SmartZone.class)
                .getResultList();
    }

    public Optional<SmartZone> findById(Long id) {
        return Optional.ofNullable(em.find(SmartZone.class, id));
    }

    public Optional<SmartZone> findByCode(String zoneCode) {
        return em.createQuery("SELECT z FROM SmartZone z WHERE z.zoneCode = :code", SmartZone.class)
                .setParameter("code", zoneCode)
                .getResultStream()
                .findFirst();
    }

    @Transactional
    public SmartZone save(SmartZone zone) {
        if (zone.getId() == null) {
            em.persist(zone);
            return zone;
        } else {
            return em.merge(zone);
        }
    }

    @Transactional
    public boolean deleteById(Long id) {
        SmartZone zone = em.find(SmartZone.class, id);
        if (zone != null) {
            em.remove(zone);
            return true;
        }
        return false;
    }
}
