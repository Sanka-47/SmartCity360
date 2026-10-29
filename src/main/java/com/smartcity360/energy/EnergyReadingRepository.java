package com.smartcity360.energy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/**
 * Repository bean providing persistence operations for Smart Meter Streams.
 */
@ApplicationScoped
public class EnergyReadingRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public List<EnergyReading> findRecentByZone(Long zoneId, int limit) {
        return em.createQuery("SELECT e FROM EnergyReading e WHERE e.zone.id = :zoneId ORDER BY e.recordedAt DESC", EnergyReading.class)
                .setParameter("zoneId", zoneId)
                .setMaxResults(limit)
                .getResultList();
    }

    public List<EnergyReading> findRecentByMeter(String meterId, int limit) {
        return em.createQuery("SELECT e FROM EnergyReading e WHERE e.meterId = :meterId ORDER BY e.recordedAt DESC", EnergyReading.class)
                .setParameter("meterId", meterId)
                .setMaxResults(limit)
                .getResultList();
    }

    @Transactional
    public EnergyReading recordReading(EnergyReading reading) {
        em.persist(reading);
        return reading;
    }
}
