package com.smartcity360.policies;

import com.smartcity360.common.ApiResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

/**
 * Feature E: REST Endpoint for Policy DSL Rule Interpretation and Real-Time Telemetry Evaluation.
 */
@Path("/policies/interpreter")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PolicyInterpreterResource {

    @Inject
    private PolicyInterpreterService interpreterService;

    @GET
    @Path("/rules")
    public Response getAllRules() {
        List<PolicyRuleEntity> rules = interpreterService.getAllRules();
        return Response.ok(ApiResponse.ok("Stored municipal policy rules", rules)).build();
    }

    @POST
    @Path("/rules")
    public Response createRule(RuleCreationRequest request) {
        PolicyRuleEntity created = interpreterService.saveRule(
                request.ruleName(),
                request.ruleExpression(),
                request.description()
        );
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Policy rule registered successfully", created))
                .build();
    }

    @POST
    @Path("/evaluate/{ruleName}")
    public Response evaluateRule(
            @PathParam("ruleName") String ruleName,
            Map<String, Object> sensorContext) {
        PolicyEvaluationResult result = interpreterService.evaluateRule(ruleName, sensorContext);
        return Response.ok(ApiResponse.ok("Rule evaluated against sensor context", result)).build();
    }

    @POST
    @Path("/evaluate-ad-hoc")
    public Response evaluateAdHoc(AdHocEvaluationRequest request) {
        PolicyEvaluationResult result = interpreterService.evaluateExpression(
                request.dslExpression(),
                request.sensorContext()
        );
        return Response.ok(ApiResponse.ok("Ad-hoc DSL expression evaluated", result)).build();
    }

    @POST
    @Path("/audit-all")
    public Response auditAll(Map<String, Object> sensorContext) {
        List<PolicyEvaluationResult> results = interpreterService.evaluateAllRules(sensorContext);
        return Response.ok(ApiResponse.ok("All policy rules audited against sensor context", results)).build();
    }

    public record RuleCreationRequest(String ruleName, String ruleExpression, String description) {}
    public record AdHocEvaluationRequest(String dslExpression, Map<String, Object> sensorContext) {}
}
