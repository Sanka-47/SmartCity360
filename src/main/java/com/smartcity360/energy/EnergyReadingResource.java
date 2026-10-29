package com.smartcity360.energy;

import com.smartcity360.common.ApiResponse;
import com.smartcity360.common.ResourceNotFoundException;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/**
 * Feature A: Energy Meter Streams REST Endpoint.
 * Ingests and queries telemetry streams processed through the Decorator pipeline.
 */
@Path("/energy")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EnergyReadingResource {

    @Inject
    private EnergyService energyService;

    @GET
    public Response getAllReadings() {
        List<EnergyReading> readings = energyService.getAllReadings();
        return Response.ok(ApiResponse.ok(readings)).build();
    }

    @GET
    @Path("/{id}")
    public Response getReadingById(@PathParam("id") Long id) {
        EnergyReading reading = energyService.getReadingById(id)
                .orElseThrow(() -> new ResourceNotFoundException("EnergyReading", id));
        return Response.ok(ApiResponse.ok(reading)).build();
    }

    @GET
    @Path("/meter/{meterId}")
    public Response getReadingsByMeter(@PathParam("meterId") String meterId) {
        List<EnergyReading> readings = energyService.getReadingsByMeter(meterId);
        return Response.ok(ApiResponse.ok(readings)).build();
    }

    @POST
    @Path("/stream")
    public Response ingestTelemetry(EnergyStreamRequest request) {
        EnergyReading reading = energyService.ingestTelemetry(
                request.meterId(),
                request.rawPayload(),
                request.authenticate(),
                request.authToken(),
                request.compress(),
                request.encrypt()
        );

        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Telemetry reading ingested and secured successfully", reading))
                .build();
    }

    @DELETE
    @Path("/{id}")
    public Response deleteReading(@PathParam("id") Long id) {
        boolean deleted = energyService.deleteReading(id);
        if (!deleted) {
            throw new ResourceNotFoundException("EnergyReading", id);
        }
        return Response.ok(ApiResponse.ok("Reading deleted successfully", null)).build();
    }

    public record EnergyStreamRequest(
            String meterId,
            String rawPayload,
            boolean authenticate,
            String authToken,
            boolean compress,
            boolean encrypt
    ) {
        public EnergyStreamRequest(String meterId, String rawPayload) {
            this(meterId, rawPayload, true, AuthenticationDecorator.DEFAULT_AUTH_TOKEN, true, true);
        }
    }
}
