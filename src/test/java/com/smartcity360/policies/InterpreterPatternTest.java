package com.smartcity360.policies;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Feature E: Interpreter Pattern Unit Tests")
class InterpreterPatternTest {

    @Test
    @DisplayName("TerminalExpression should evaluate numeric comparisons accurately")
    void testTerminalNumericComparisons() {
        TerminalExpression gt = new TerminalExpression("noise_level", ">", "70");
        TerminalExpression lte = new TerminalExpression("parking_hour", "<=", "18");
        TerminalExpression eq = new TerminalExpression("speed", "==", "25");
        TerminalExpression neq = new TerminalExpression("status_code", "!=", "200");

        Map<String, Object> context = Map.of(
                "noise_level", 75.5,
                "parking_hour", 14,
                "speed", 25.0,
                "status_code", 404
        );

        assertTrue(gt.interpret(context));
        assertTrue(lte.interpret(context));
        assertTrue(eq.interpret(context));
        assertTrue(neq.interpret(context));

        // Test boundary / failure conditions
        Map<String, Object> failingContext = Map.of(
                "noise_level", 65.0,
                "parking_hour", 19,
                "speed", 30.0,
                "status_code", 200
        );

        assertFalse(gt.interpret(failingContext));
        assertFalse(lte.interpret(failingContext));
        assertFalse(eq.interpret(failingContext));
        assertFalse(neq.interpret(failingContext));
    }

    @Test
    @DisplayName("TerminalExpression should evaluate String and Boolean comparisons accurately")
    void testTerminalStringAndBooleanComparisons() {
        TerminalExpression eqString = new TerminalExpression("zone_status", "==", "ACTIVE");
        TerminalExpression neqString = new TerminalExpression("zone_status", "!=", "LOCKDOWN");

        Map<String, Object> context = Map.of("zone_status", "ACTIVE");

        assertTrue(eqString.interpret(context));
        assertTrue(neqString.interpret(context));

        Map<String, Object> falseContext = Map.of("zone_status", "LOCKDOWN");
        assertFalse(eqString.interpret(falseContext));
        assertFalse(neqString.interpret(falseContext));
    }

    @Test
    @DisplayName("TerminalExpression should return false gracefully if variable is missing in context")
    void testTerminalMissingContext() {
        TerminalExpression expr = new TerminalExpression("missing_sensor", ">", "50");
        Map<String, Object> context = Map.of("other_sensor", 100);

        assertFalse(expr.interpret(context));
        assertFalse(expr.interpret(null));
        assertFalse(expr.interpret(new HashMap<>()));
    }

    @Test
    @DisplayName("TerminalExpression.parse should correctly parse condition strings")
    void testTerminalParse() {
        TerminalExpression expr = TerminalExpression.parse("noise_level > 70");
        assertEquals("noise_level", expr.getVariableName());
        assertEquals(">", expr.getOperator());
        assertEquals("70", expr.getTargetValue());

        TerminalExpression expr2 = TerminalExpression.parse("parking_hour <= 18");
        assertEquals("parking_hour", expr2.getVariableName());
        assertEquals("<=", expr2.getOperator());
        assertEquals("18", expr2.getTargetValue());
    }

    @Test
    @DisplayName("NonTerminalExpression should evaluate AND logical conjunctions")
    void testNonTerminalAnd() {
        Expression left = new TerminalExpression("noise_level", ">", "70");
        Expression right = new TerminalExpression("hour", ">=", "22");
        NonTerminalExpression andExpr = new NonTerminalExpression(left, "AND", right);

        // Both true -> true
        assertTrue(andExpr.interpret(Map.of("noise_level", 75, "hour", 23)));

        // Left true, right false -> false
        assertFalse(andExpr.interpret(Map.of("noise_level", 75, "hour", 14)));

        // Left false, right true -> false
        assertFalse(andExpr.interpret(Map.of("noise_level", 60, "hour", 23)));

        // Both false -> false
        assertFalse(andExpr.interpret(Map.of("noise_level", 60, "hour", 14)));
    }

    @Test
    @DisplayName("NonTerminalExpression should evaluate OR logical disjunctions")
    void testNonTerminalOr() {
        Expression left = new TerminalExpression("grid_load", ">", "85");
        Expression right = new TerminalExpression("ambient_temp", ">", "38");
        NonTerminalExpression orExpr = new NonTerminalExpression(left, "OR", right);

        // Left true, right false -> true
        assertTrue(orExpr.interpret(Map.of("grid_load", 90, "ambient_temp", 25)));

        // Left false, right true -> true
        assertTrue(orExpr.interpret(Map.of("grid_load", 50, "ambient_temp", 42)));

        // Both true -> true
        assertTrue(orExpr.interpret(Map.of("grid_load", 92, "ambient_temp", 40)));

        // Both false -> false
        assertFalse(orExpr.interpret(Map.of("grid_load", 70, "ambient_temp", 28)));
    }

    @Test
    @DisplayName("Composite AST of nested NonTerminalExpressions should evaluate complex boolean logic")
    void testCompositeExpressionTree() {
        // (noise_level > 70 AND hour >= 22) OR (vibration > 80)
        Expression termNoise = new TerminalExpression("noise_level", ">", "70");
        Expression termHour = new TerminalExpression("hour", ">=", "22");
        Expression andSubtree = new NonTerminalExpression(termNoise, "AND", termHour);

        Expression termVib = new TerminalExpression("vibration", ">", "80");
        Expression rootAst = new NonTerminalExpression(andSubtree, "OR", termVib);

        // Subtree 1 true -> root true
        assertTrue(rootAst.interpret(Map.of("noise_level", 85, "hour", 23, "vibration", 10)));

        // Subtree 2 true -> root true
        assertTrue(rootAst.interpret(Map.of("noise_level", 50, "hour", 10, "vibration", 95)));

        // Both false -> root false
        assertFalse(rootAst.interpret(Map.of("noise_level", 50, "hour", 10, "vibration", 30)));
    }
}
