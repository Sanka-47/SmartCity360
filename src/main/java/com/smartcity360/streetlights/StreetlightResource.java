package com.smartcity360.streetlights;

import com.smartcity360.common.ApiResponse;
import com.smartcity360.common.BusinessException;
import com.smartcity360.common.ResourceNotFoundException;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Feature D: Street Light Simulator REST Endpoint.
 */
@Path("/streetlights")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class StreetlightResource {

    @Inject
    private StreetlightRepository streetlightRepository;

    @GET
    public Response getAllStreetlights(@QueryParam("zoneId") Long zoneId) {
        List<Streetlight> streetlights = (zoneId != null)
                ? streetlightRepository.findByZone(zoneId)
                : streetlightRepository.findAll();
        return Response.ok(ApiResponse.ok(streetlights)).build();
    }

    @GET
    @Path("/{id}")
    public Response getById(@PathParam("id") Long id) {
        Streetlight light = streetlightRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Streetlight", id));
        return Response.ok(ApiResponse.ok(light)).build();
    }

    @POST
    @Path("/{id}/dimmer")
    public Response adjustBrightness(@PathParam("id") Long id, DimmerCommand command) {
        if (command.brightness() < 0 || command.brightness() > 100) {
            throw new BusinessException("Brightness level must be between 0 and 100 percent");
        }

        Streetlight light = streetlightRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Streetlight", id));

        light.setBrightnessLevel(command.brightness());
        if (command.brightness() == 0) {
            light.setStatus(StreetlightStatus.OFF);
        } else if (command.brightness() < 100) {
            light.setStatus(StreetlightStatus.DIMMED);
        } else {
            light.setStatus(StreetlightStatus.ON);
        }
        light.setLastPingAt(LocalDateTime.now());

        Streetlight updated = streetlightRepository.save(light);
        return Response.ok(ApiResponse.ok("Streetlight brightness adjusted", updated)).build();
    }

    public record DimmerCommand(int brightness) {}
}
