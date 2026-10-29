package com.smartcity360.policies;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Feature E: Encapsulates the outcome of evaluating a policy DSL rule against sensor context.
 */
public record PolicyEvaluationResult(
        String ruleName,
        String expression,
        Map<String, Object> sensorContext,
        boolean ruleTriggered,
        String action,
        String explanation,
        LocalDateTime evaluatedAt
) implements Serializable {

    public PolicyEvaluationResult(String ruleName, String expression, Map<String, Object> sensorContext,
                                  boolean ruleTriggered, String action, String explanation) {
        this(ruleName, expression, sensorContext, ruleTriggered, action, explanation, LocalDateTime.now());
    }
}
