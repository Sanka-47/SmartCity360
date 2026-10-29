package com.smartcity360.zones;

import com.smartcity360.common.ApiResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/**
 * Feature B: REST Endpoint for Hierarchical Smart Zones (Composite Pattern).
 */
@Path("/zones/hierarchy")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ZoneHierarchyResource {

    @Inject
    private ZoneService zoneService;

    @GET
    public Response getAllNodes() {
        List<ZoneEntity> all = zoneService.getAllZones();
        return Response.ok(ApiResponse.ok(all)).build();
    }

    @GET
    @Path("/tree")
    public Response getFullTree() {
        CityComponent tree = zoneService.buildFullCompositeTree();
        return Response.ok(ApiResponse.ok(tree.toString())).build();
    }

    @GET
    @Path("/{id}/usage")
    public Response getTotalUsage(@PathParam("id") Long id) {
        double usage = zoneService.reportTotalUsage(id);
        return Response.ok(ApiResponse.ok("Total energy consumption (kWh)", usage)).build();
    }

    @POST
    @Path("/{id}/shutdown")
    public Response shutdownPower(@PathParam("id") Long id) {
        zoneService.shutdownZonePower(id);
        return Response.ok(ApiResponse.ok("Power recursively shut down for zone and all descendants", id)).build();
    }

    @POST
    @Path("/{id}/restore")
    public Response restorePower(@PathParam("id") Long id) {
        zoneService.restoreZonePower(id);
        return Response.ok(ApiResponse.ok("Power restored for zone and all descendants", id)).build();
    }
}
