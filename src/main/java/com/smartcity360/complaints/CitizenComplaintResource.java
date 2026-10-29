package com.smartcity360.complaints;

import com.smartcity360.common.ApiResponse;
import com.smartcity360.common.ResourceNotFoundException;
import com.smartcity360.zones.SmartZone;
import com.smartcity360.zones.SmartZoneRepository;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;

/**
 * Feature C: Citizen Complaints REST Endpoint.
 */
@Path("/complaints")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CitizenComplaintResource {

    @Inject
    private CitizenComplaintRepository complaintRepository;

    @Inject
    private SmartZoneRepository zoneRepository;

    @GET
    public Response getComplaints(@QueryParam("status") ComplaintStatus status) {
        List<CitizenComplaint> complaints = (status != null)
                ? complaintRepository.findByStatus(status)
                : complaintRepository.findAll();
        return Response.ok(ApiResponse.ok(complaints)).build();
    }

    @GET
    @Path("/{ticketNumber}")
    public Response getByTicketNumber(@PathParam("ticketNumber") String ticketNumber) {
        CitizenComplaint complaint = complaintRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", ticketNumber));
        return Response.ok(ApiResponse.ok(complaint)).build();
    }

    @POST
    public Response submitComplaint(ComplaintSubmissionRequest request) {
        SmartZone zone = null;
        if (request.zoneId() != null) {
            zone = zoneRepository.findById(request.zoneId()).orElse(null);
        }

        String ticketNumber = "CMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        CitizenComplaint complaint = new CitizenComplaint(
                ticketNumber,
                request.citizenName(),
                request.citizenEmail(),
                request.category(),
                request.title(),
                request.description(),
                request.priority(),
                zone
        );

        CitizenComplaint created = complaintRepository.save(complaint);
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Complaint registered with ticket: " + ticketNumber, created))
                .build();
    }

    @PATCH
    @Path("/{id}/status")
    public Response updateStatus(@PathParam("id") Long id, StatusUpdateRequest update) {
        CitizenComplaint complaint = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", id));

        complaint.setStatus(update.newStatus());
        if (update.resolutionNotes() != null) {
            complaint.setResolutionNotes(update.resolutionNotes());
        }
        if (update.assignedOfficer() != null) {
            complaint.setAssignedOfficer(update.assignedOfficer());
        }

        CitizenComplaint updated = complaintRepository.save(complaint);
        return Response.ok(ApiResponse.ok("Complaint status updated", updated)).build();
    }

    public record ComplaintSubmissionRequest(
            String citizenName,
            String citizenEmail,
            String category,
            String title,
            String description,
            ComplaintPriority priority,
            Long zoneId
    ) {}

    public record StatusUpdateRequest(
            ComplaintStatus newStatus,
            String assignedOfficer,
            String resolutionNotes
    ) {}
}
