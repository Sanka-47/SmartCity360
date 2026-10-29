package com.smartcity360.audit;

import com.smartcity360.common.ApiResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/audit")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuditResource {

    @Inject
    private AuditService auditService;

    @GET
    public Response getRecentAuditLogs(@QueryParam("limit") @DefaultValue("50") int limit) {
        List<AuditLog> logs = auditService.getRecentLogs(limit);
        return Response.ok(ApiResponse.ok(logs)).build();
    }
}
