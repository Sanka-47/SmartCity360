package com.smartcity360.complaints;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/**
 * Repository bean providing persistence operations for Citizen Complaints.
 */
@ApplicationScoped
public class CitizenComplaintRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public List<CitizenComplaint> findAll() {
        return em.createQuery("SELECT c FROM CitizenComplaint c ORDER BY c.createdAt DESC", CitizenComplaint.class)
                .getResultList();
    }

    public Optional<CitizenComplaint> findById(Long id) {
        return Optional.ofNullable(em.find(CitizenComplaint.class, id));
    }

    public Optional<CitizenComplaint> findByTicketNumber(String ticketNumber) {
        return em.createQuery("SELECT c FROM CitizenComplaint c WHERE c.ticketNumber = :ticket", CitizenComplaint.class)
                .setParameter("ticket", ticketNumber)
                .getResultStream()
                .findFirst();
    }

    public List<CitizenComplaint> findByStatus(ComplaintStatus status) {
        return em.createQuery("SELECT c FROM CitizenComplaint c WHERE c.status = :status ORDER BY c.createdAt DESC", CitizenComplaint.class)
                .setParameter("status", status)
                .getResultList();
    }

    @Transactional
    public CitizenComplaint save(CitizenComplaint complaint) {
        if (complaint.getId() == null) {
            em.persist(complaint);
            return complaint;
        } else {
            return em.merge(complaint);
        }
    }
}
