package com.smartcity360.energy;

import com.smartcity360.common.ApiResponse;
import com.smartcity360.common.ResourceNotFoundException;
import com.smartcity360.zones.SmartZone;
import com.smartcity360.zones.SmartZoneRepository;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Feature A: Energy Meter Streams REST Endpoint.
 */
@Path("/energy")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EnergyReadingResource {

    @Inject
    private EnergyReadingRepository energyRepository;

    @Inject
    private SmartZoneRepository zoneRepository;

    @GET
    @Path("/zone/{zoneId}")
    public Response getReadingsByZone(@PathParam("zoneId") Long zoneId,
                                      @QueryParam("limit") @DefaultValue("50") int limit) {
        List<EnergyReading> readings = energyRepository.findRecentByZone(zoneId, limit);
        return Response.ok(ApiResponse.ok(readings)).build();
    }

    @GET
    @Path("/meter/{meterId}")
    public Response getReadingsByMeter(@PathParam("meterId") String meterId,
                                       @QueryParam("limit") @DefaultValue("50") int limit) {
        List<EnergyReading> readings = energyRepository.findRecentByMeter(meterId, limit);
        return Response.ok(ApiResponse.ok(readings)).build();
    }

    @POST
    @Path("/stream")
    public Response ingestTelemetry(EnergyStreamRequest request) {
        SmartZone zone = zoneRepository.findById(request.zoneId())
                .orElseThrow(() -> new ResourceNotFoundException("SmartZone", request.zoneId()));

        EnergyReading reading = new EnergyReading(
                request.meterId(),
                zone,
                request.kwhReading(),
                request.voltage() != null ? request.voltage() : new BigDecimal("230.00"),
                request.currentAmperes() != null ? request.currentAmperes() : BigDecimal.ZERO,
                request.powerFactor() != null ? request.powerFactor() : new BigDecimal("0.95"),
                request.recordedAt() != null ? request.recordedAt() : LocalDateTime.now()
        );

        EnergyReading saved = energyRepository.recordReading(reading);
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Telemetry reading recorded successfully", saved))
                .build();
    }

    public record EnergyStreamRequest(
            String meterId,
            Long zoneId,
            BigDecimal kwhReading,
            BigDecimal voltage,
            BigDecimal currentAmperes,
            BigDecimal powerFactor,
            LocalDateTime recordedAt
    ) {}
}
