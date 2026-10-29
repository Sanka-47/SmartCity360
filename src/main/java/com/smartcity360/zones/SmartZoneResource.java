package com.smartcity360.zones;

import com.smartcity360.common.ApiResponse;
import com.smartcity360.common.ResourceNotFoundException;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/**
 * Feature B: Smart Zones REST Endpoint.
 */
@Path("/zones")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SmartZoneResource {

    @Inject
    private SmartZoneRepository zoneRepository;

    @GET
    public Response getAllZones() {
        List<SmartZone> zones = zoneRepository.findAll();
        return Response.ok(ApiResponse.ok(zones)).build();
    }

    @GET
    @Path("/{id}")
    public Response getZoneById(@PathParam("id") Long id) {
        SmartZone zone = zoneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SmartZone", id));
        return Response.ok(ApiResponse.ok(zone)).build();
    }

    @POST
    public Response createZone(SmartZone zone) {
        SmartZone created = zoneRepository.save(zone);
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Zone created successfully", created))
                .build();
    }

    @DELETE
    @Path("/{id}")
    public Response deleteZone(@PathParam("id") Long id) {
        boolean deleted = zoneRepository.deleteById(id);
        if (!deleted) {
            throw new ResourceNotFoundException("SmartZone", id);
        }
        return Response.ok(ApiResponse.ok("Zone deleted successfully", null)).build();
    }
}
