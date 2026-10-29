package com.smartcity360.policies;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Feature E: Interpreter Pattern - TerminalExpression
 * Leaf node in the policy AST that evaluates comparisons between a sensor context variable
 * and a target literal value (e.g. "noise_level > 70" or "parking_hour <= 18").
 */
public class TerminalExpression implements Expression {

    private static final Pattern COMPARISON_PATTERN =
            Pattern.compile("^\\s*([a-zA-Z0-9_.]+)\\s*(>=|<=|==|!=|>|<|=)\\s*(.+?)\\s*$");

    private final String variableName;
    private final String operator;
    private final String targetValue;

    public TerminalExpression(String variableName, String operator, String targetValue) {
        this.variableName = Objects.requireNonNull(variableName, "variableName must not be null").trim();
        this.operator = Objects.requireNonNull(operator, "operator must not be null").trim();
        this.targetValue = Objects.requireNonNull(targetValue, "targetValue must not be null").trim();
    }

    /**
     * Parses a single comparison string (e.g., "noise_level > 70" or "status == ACTIVE")
     * into a TerminalExpression instance.
     *
     * @param expression String to parse
     * @return TerminalExpression node
     */
    public static TerminalExpression parse(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("Terminal expression cannot be blank");
        }
        Matcher matcher = COMPARISON_PATTERN.matcher(expression.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid terminal comparison syntax: '" + expression + 
                    "'. Expected format: '<variable> <operator> <value>' (e.g. 'noise_level > 70')");
        }
        return new TerminalExpression(matcher.group(1), matcher.group(2), matcher.group(3));
    }

    @Override
    public boolean interpret(Map<String, Object> context) {
        if (context == null || !context.containsKey(variableName)) {
            // Context lacks the required sensor telemetry metric
            return false;
        }

        Object rawContextValue = context.get(variableName);
        if (rawContextValue == null) {
            return false;
        }

        // 1. Attempt numerical comparison if both operands are numeric
        Double contextNum = tryParseDouble(rawContextValue);
        Double targetNum = tryParseDouble(targetValue);

        if (contextNum != null && targetNum != null) {
            return evaluateNumeric(contextNum, operator, targetNum);
        }

        // 2. Fall back to String / Boolean equality comparison
        return evaluateString(String.valueOf(rawContextValue), operator, targetValue);
    }

    private boolean evaluateNumeric(double contextVal, String op, double targetVal) {
        return switch (op) {
            case ">" -> contextVal > targetVal;
            case "<" -> contextVal < targetVal;
            case ">=" -> contextVal >= targetVal;
            case "<=" -> contextVal <= targetVal;
            case "==", "=" -> Math.abs(contextVal - targetVal) < 1e-6;
            case "!=", "<>" -> Math.abs(contextVal - targetVal) >= 1e-6;
            default -> throw new UnsupportedOperationException("Unsupported comparison operator: " + op);
        };
    }

    private boolean evaluateString(String contextVal, String op, String targetVal) {
        // Strip optional surrounding quotes from target value: 'ACTIVE' -> ACTIVE
        String cleanTarget = targetVal.replaceAll("^['\"]|['\"]$", "");
        boolean equals = contextVal.trim().equalsIgnoreCase(cleanTarget);
        return switch (op) {
            case "==", "=" -> equals;
            case "!=", "<>" -> !equals;
            default -> throw new UnsupportedOperationException(
                    "Operator '" + op + "' cannot be applied to non-numeric operands: '" + contextVal + "' and '" + targetVal + "'");
        };
    }

    private Double tryParseDouble(Object obj) {
        if (obj instanceof Number num) {
            return num.doubleValue();
        }
        try {
            String str = String.valueOf(obj).trim();
            // Remove trailing % if present (e.g., "85%" -> 85.0)
            if (str.endsWith("%")) {
                str = str.substring(0, str.length() - 1).trim();
            }
            return Double.parseDouble(str);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String getVariableName() {
        return variableName;
    }

    public String getOperator() {
        return operator;
    }

    public String getTargetValue() {
        return targetValue;
    }

    @Override
    public String toString() {
        return variableName + " " + operator + " " + targetValue;
    }
}
