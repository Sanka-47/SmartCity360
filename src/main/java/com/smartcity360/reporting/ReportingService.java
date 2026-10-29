package com.smartcity360.reporting;

import com.smartcity360.complaints.ComplaintStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;

@ApplicationScoped
public class ReportingService {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public ReportSummaryDto generateCityWideSummary() {
        long totalZones = em.createQuery("SELECT COUNT(z) FROM SmartZone z", Long.class).getSingleResult();
        long totalComplaints = em.createQuery("SELECT COUNT(c) FROM CitizenComplaint c", Long.class).getSingleResult();
        long pendingComplaints = em.createQuery(
                "SELECT COUNT(c) FROM CitizenComplaint c WHERE c.status IN (:s1, :s2)", Long.class)
                .setParameter("s1", ComplaintStatus.SUBMITTED)
                .setParameter("s2", ComplaintStatus.IN_PROGRESS)
                .getSingleResult();
        long totalStreetlights = em.createQuery("SELECT COUNT(s) FROM StreetLightEntity s", Long.class).getSingleResult();

        return new ReportSummaryDto(
                totalZones,
                totalComplaints,
                pendingComplaints,
                totalStreetlights,
                LocalDateTime.now()
        );
    }
}
