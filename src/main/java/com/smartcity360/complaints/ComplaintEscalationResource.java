package com.smartcity360.complaints;

import com.smartcity360.common.ApiResponse;
import com.smartcity360.common.ResourceNotFoundException;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/**
 * REST Endpoint for Feature C: Citizen Complaint Escalation (Chain of Responsibility).
 */
@Path("/complaints/escalation")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ComplaintEscalationResource {

    @Inject
    private ComplaintService complaintService;

    @GET
    public Response getAllComplaints() {
        List<ComplaintEntity> list = complaintService.getAllComplaints();
        return Response.ok(ApiResponse.ok(list)).build();
    }

    @GET
    @Path("/{id}")
    public Response getComplaintById(@PathParam("id") Long id) {
        ComplaintEntity entity = complaintService.getComplaintById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ComplaintEntity", id));
        return Response.ok(ApiResponse.ok(entity)).build();
    }

    @POST
    public Response submitComplaint(ComplaintRequest request) {
        ComplaintEntity entity = complaintService.processComplaint(
                request.citizenName(),
                request.description(),
                request.severityLevel()
        );
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Complaint dispatched through escalation chain", entity))
                .build();
    }

    public record ComplaintRequest(
            String citizenName,
            String description,
            String severityLevel
    ) {}
}
