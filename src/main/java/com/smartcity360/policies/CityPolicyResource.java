package com.smartcity360.policies;

import com.smartcity360.common.ApiResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/**
 * Feature E: City Policy REST Endpoint.
 */
@Path("/policies")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CityPolicyResource {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    @Inject
    private PolicyParserService parserService;

    @GET
    public Response getAllPolicies() {
        List<CityPolicy> policies = em.createQuery("SELECT p FROM CityPolicy p", CityPolicy.class).getResultList();
        return Response.ok(ApiResponse.ok(policies)).build();
    }

    @POST
    @Transactional
    public Response createPolicy(PolicyCreationRequest request) {
        PolicyParserService.ParsedPolicy parsed = parserService.parse(request.dslExpression());

        CityPolicy policy = new CityPolicy(
                request.policyCode(),
                request.title(),
                request.policyType(),
                request.dslExpression(),
                true
        );
        em.persist(policy);

        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Policy parsed and registered successfully", policy))
                .build();
    }

    public record PolicyCreationRequest(
            String policyCode,
            String title,
            String policyType,
            String dslExpression
    ) {}
}
