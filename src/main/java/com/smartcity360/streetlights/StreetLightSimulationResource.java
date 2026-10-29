package com.smartcity360.streetlights;

import com.smartcity360.common.ApiResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * Feature D: Street Light Flyweight Simulator REST Resource
 * Exposes endpoints to trigger mass simulations and inspect flyweight memory metrics.
 */
@Path("/streetlights/simulation")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class StreetLightSimulationResource {

    @Inject
    private StreetLightService streetLightService;

    @GET
    public Response runSimulation(
            @QueryParam("count") @DefaultValue("10000") int count,
            @QueryParam("modelKey") @DefaultValue("URBAN-LED-PRO-100") String modelKey) {
        StreetLightService.SimulationSummary summary = streetLightService.simulateMassDeployment(count, modelKey);
        return Response.ok(ApiResponse.ok("Mass streetlight simulation executed successfully", summary)).build();
    }

    @GET
    @Path("/models")
    public Response getFlyweightModels() {
        Map<String, SharedStreetLightProperties> models = streetLightService.getFactory().getAllCachedModels();
        return Response.ok(ApiResponse.ok("Active cached Flyweight models in memory", models)).build();
    }

    @GET
    @Path("/memory-savings")
    public Response getMemorySavings(@QueryParam("count") @DefaultValue("10000") int count) {
        SharedStreetLightFactory.MemorySavingsDto dto = streetLightService.getFactory().estimateMemorySavings(count);
        return Response.ok(ApiResponse.ok("Flyweight pattern memory footprint analysis", dto)).build();
    }
}
