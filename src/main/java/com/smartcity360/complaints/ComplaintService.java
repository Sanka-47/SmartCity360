package com.smartcity360.complaints;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service Layer for Feature C: Escalation of Citizen Complaints.
 * Wires together the sequential Chain of Responsibility:
 * LocalStaffHandler -> SupervisorHandler -> CityManagerHandler,
 * executes automated complaint routing, and persists outcomes to MySQL.
 */
@ApplicationScoped
public class ComplaintService {

    private static final Logger LOGGER = Logger.getLogger(ComplaintService.class.getName());

    @Inject
    private ComplaintRepository repository;

    private ComplaintHandler chainRoot;

    public ComplaintService() {
    }

    public ComplaintService(ComplaintRepository repository) {
        this.repository = repository;
        initChain();
    }

    @PostConstruct
    public void initChain() {
        // Construct handler pipeline: Local Staff -> Supervisor -> City Manager
        ComplaintHandler localStaff = new LocalStaffHandler();
        ComplaintHandler supervisor = new SupervisorHandler();
        ComplaintHandler cityManager = new CityManagerHandler();

        localStaff.setNextHandler(supervisor);
        supervisor.setNextHandler(cityManager);

        this.chainRoot = localStaff;
        LOGGER.info("ComplaintService: Chain of Responsibility initialized: LocalStaff -> Supervisor -> CityManager");
    }

    /**
     * Processes an incoming citizen complaint through the handler chain and persists
     * the resulting entity with status, handler, and notes.
     *
     * @param citizenName Citizen's full name
     * @param description Narrative of the issue/incident
     * @param severityLevel Severity classification (Low, Medium, High, Critical)
     * @return Persisted ComplaintEntity
     */
    @Transactional
    public ComplaintEntity processComplaint(String citizenName, String description, String severityLevel) {
        if (citizenName == null || citizenName.isBlank()) {
            throw new IllegalArgumentException("Citizen name cannot be empty");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Complaint description cannot be empty");
        }
        if (severityLevel == null || severityLevel.isBlank()) {
            severityLevel = "Low";
        }

        LOGGER.log(Level.INFO, "Processing complaint from [{0}] with severity ''{1}''...",
                new Object[]{citizenName, severityLevel});

        // 1. Create domain request
        Complaint domainComplaint = new Complaint(citizenName.trim(), description.trim(), severityLevel.trim());

        // 2. Dispatch through Chain of Responsibility
        if (chainRoot == null) {
            initChain();
        }
        chainRoot.handleComplaint(domainComplaint);

        // 3. Map to JPA entity
        ComplaintEntity entity = new ComplaintEntity(
                domainComplaint.getCitizenName(),
                domainComplaint.getDescription(),
                domainComplaint.getSeverityLevel(),
                domainComplaint.getStatus(),
                domainComplaint.getCurrentHandler()
        );
        entity.setResolutionNotes(domainComplaint.getResolutionNotes());

        // 4. Persist to MySQL
        ComplaintEntity saved = repository.save(entity);
        LOGGER.log(Level.INFO, "Complaint ID #{0} processed by [{1}], status: {2}",
                new Object[]{saved.getId(), saved.getCurrentHandler(), saved.getStatus()});

        return saved;
    }

    public List<ComplaintEntity> getAllComplaints() {
        return repository.findAll();
    }

    public Optional<ComplaintEntity> getComplaintById(Long id) {
        return repository.findById(id);
    }

    public List<ComplaintEntity> getComplaintsBySeverity(String severity) {
        return repository.findBySeverity(severity);
    }

    public List<ComplaintEntity> getComplaintsByStatus(String status) {
        return repository.findByStatus(status);
    }

    @Transactional
    public boolean deleteComplaint(Long id) {
        return repository.deleteById(id);
    }

    public long getCount() {
        return repository.count();
    }

    public ComplaintHandler getChainRoot() {
        return chainRoot;
    }
}
