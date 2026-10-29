package com.smartcity360.policies;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Feature E: PolicyInterpreterService Unit Tests")
class PolicyInterpreterServiceTest {

    @Mock
    private PolicyRuleRepository repository;

    @InjectMocks
    private PolicyInterpreterService interpreterService;

    @Test
    @DisplayName("buildExpressionTree should parse simple terminal expression")
    void testBuildSimpleTree() {
        Expression expr = interpreterService.buildExpressionTree("noise_level > 70");
        assertNotNull(expr);
        assertTrue(expr instanceof TerminalExpression);

        assertTrue(expr.interpret(Map.of("noise_level", 75)));
        assertFalse(expr.interpret(Map.of("noise_level", 65)));
    }

    @Test
    @DisplayName("buildExpressionTree should parse compound AND and OR expressions with precedence")
    void testBuildCompoundTree() {
        Expression expr = interpreterService.buildExpressionTree("grid_load > 85 OR ambient_temp > 38");
        assertNotNull(expr);
        assertTrue(expr instanceof NonTerminalExpression);

        assertTrue(expr.interpret(Map.of("grid_load", 90, "ambient_temp", 20)));
        assertTrue(expr.interpret(Map.of("grid_load", 60, "ambient_temp", 40)));
        assertFalse(expr.interpret(Map.of("grid_load", 50, "ambient_temp", 25)));
    }

    @Test
    @DisplayName("buildExpressionTree should parse WHEN ... THEN ... policy syntax")
    void testBuildWhenThenTree() {
        Expression expr = interpreterService.buildExpressionTree("WHEN noise_level > 70 AND hour >= 22 THEN notify_patrol()");
        assertNotNull(expr);

        assertTrue(expr.interpret(Map.of("noise_level", 80, "hour", 23)));
        assertFalse(expr.interpret(Map.of("noise_level", 80, "hour", 15)));
    }

    @Test
    @DisplayName("evaluateRule should retrieve stored rule from repository and evaluate context")
    void testEvaluateStoredRule() {
        PolicyRuleEntity rule = new PolicyRuleEntity(
                "NOISE_QUIET_HOURS",
                "noise_level > 70 AND hour >= 22",
                "Quiet hours rule"
        );
        rule.setId(1L);

        when(repository.findByRuleName("NOISE_QUIET_HOURS")).thenReturn(Optional.of(rule));

        Map<String, Object> context = Map.of("noise_level", 78.5, "hour", 23);
        PolicyEvaluationResult result = interpreterService.evaluateRule("NOISE_QUIET_HOURS", context);

        assertNotNull(result);
        assertEquals("NOISE_QUIET_HOURS", result.ruleName());
        assertTrue(result.ruleTriggered());
        assertTrue(result.explanation().contains("TRIGGERED"));

        verify(repository, times(1)).findByRuleName("NOISE_QUIET_HOURS");
    }

    @Test
    @DisplayName("evaluateAllRules should evaluate every persisted rule in MySQL")
    void testEvaluateAllRules() {
        PolicyRuleEntity rule1 = new PolicyRuleEntity("RULE_1", "noise_level > 70", "Rule 1");
        PolicyRuleEntity rule2 = new PolicyRuleEntity("RULE_2", "aqi > 150", "Rule 2");

        when(repository.findAll()).thenReturn(List.of(rule1, rule2));

        Map<String, Object> context = Map.of("noise_level", 75, "aqi", 50);
        List<PolicyEvaluationResult> results = interpreterService.evaluateAllRules(context);

        assertNotNull(results);
        assertEquals(2, results.size());

        assertTrue(results.get(0).ruleTriggered());  // noise 75 > 70 -> true
        assertFalse(results.get(1).ruleTriggered()); // aqi 50 > 150 -> false
    }

    @Test
    @DisplayName("saveRule should validate DSL syntax and persist to repository")
    void testSaveRuleValidSyntax() {
        PolicyRuleEntity entity = new PolicyRuleEntity("VALID_RULE", "speed > 25 AND school_hours == 1", "School speed");
        entity.setId(10L);

        when(repository.save(any(PolicyRuleEntity.class))).thenReturn(entity);

        PolicyRuleEntity saved = interpreterService.saveRule("VALID_RULE", "speed > 25 AND school_hours == 1", "School speed");

        assertNotNull(saved);
        assertEquals(10L, saved.getId());
        assertEquals("VALID_RULE", saved.getRuleName());
        verify(repository, times(1)).save(any(PolicyRuleEntity.class));
    }

    @Test
    @DisplayName("saveRule should throw exception for malformed DSL expression")
    void testSaveRuleMalformedSyntax() {
        assertThrows(IllegalArgumentException.class, () -> 
                interpreterService.saveRule("BAD_RULE", "invalid expression with no operator", "desc"));
        verify(repository, never()).save(any());
    }
}
