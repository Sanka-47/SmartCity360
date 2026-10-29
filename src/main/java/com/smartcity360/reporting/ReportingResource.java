package com.smartcity360.reporting;

import com.smartcity360.common.ApiResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/reports")
@Produces(MediaType.APPLICATION_JSON)
public class ReportingResource {

    @Inject
    private ReportingService reportingService;

    @GET
    @Path("/summary")
    public Response getCitySummary() {
        ReportSummaryDto summary = reportingService.generateCityWideSummary();
        return Response.ok(ApiResponse.ok(summary)).build();
    }
}
