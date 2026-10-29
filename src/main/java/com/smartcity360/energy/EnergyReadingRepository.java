package com.smartcity360.energy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing JPA EntityManager persistence operations
 * for EnergyReading records in MySQL.
 */
@ApplicationScoped
public class EnergyReadingRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public EnergyReadingRepository() {
    }

    public EnergyReadingRepository(EntityManager em) {
        this.em = em;
    }

    @Transactional
    public EnergyReading save(EnergyReading reading) {
        if (reading.getId() == null) {
            em.persist(reading);
            return reading;
        } else {
            return em.merge(reading);
        }
    }

    public List<EnergyReading> findAll() {
        return em.createQuery("SELECT e FROM EnergyReading e ORDER BY e.timestamp DESC", EnergyReading.class)
                .getResultList();
    }

    public Optional<EnergyReading> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(EnergyReading.class, id));
    }

    public List<EnergyReading> findByMeterId(String meterId) {
        return em.createQuery("SELECT e FROM EnergyReading e WHERE e.meterId = :meterId ORDER BY e.timestamp DESC", EnergyReading.class)
                .setParameter("meterId", meterId)
                .getResultList();
    }

    @Transactional
    public boolean deleteById(Long id) {
        EnergyReading reading = em.find(EnergyReading.class, id);
        if (reading != null) {
            em.remove(reading);
            return true;
        }
        return false;
    }

    public long count() {
        return em.createQuery("SELECT COUNT(e) FROM EnergyReading e", Long.class)
                .getSingleResult();
    }
}
