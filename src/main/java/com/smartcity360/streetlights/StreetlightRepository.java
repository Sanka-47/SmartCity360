package com.smartcity360.streetlights;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing persistence operations for Streetlights.
 */
@ApplicationScoped
public class StreetlightRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public List<Streetlight> findAll() {
        return em.createQuery("SELECT s FROM Streetlight s ORDER BY s.poleCode ASC", Streetlight.class)
                .getResultList();
    }

    public List<Streetlight> findByZone(Long zoneId) {
        return em.createQuery("SELECT s FROM Streetlight s WHERE s.zone.id = :zoneId", Streetlight.class)
                .setParameter("zoneId", zoneId)
                .getResultList();
    }

    public Optional<Streetlight> findById(Long id) {
        return Optional.ofNullable(em.find(Streetlight.class, id));
    }

    public Optional<Streetlight> findByPoleCode(String poleCode) {
        return em.createQuery("SELECT s FROM Streetlight s WHERE s.poleCode = :code", Streetlight.class)
                .setParameter("code", poleCode)
                .getResultStream()
                .findFirst();
    }

    @Transactional
    public Streetlight save(Streetlight streetlight) {
        if (streetlight.getId() == null) {
            em.persist(streetlight);
            return streetlight;
        } else {
            return em.merge(streetlight);
        }
    }
}
