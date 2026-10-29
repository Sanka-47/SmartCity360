package com.smartcity360.policies;

import java.util.Map;

/**
 * Feature E: Interpreter Pattern - Expression Interface.
 * Declares the interpret operation shared by all nodes in the Abstract Syntax Tree (AST).
 */
public interface Expression {

    /**
     * Interprets the expression against the provided dynamic context (e.g. real-time sensor readings).
     *
     * @param context Key-value map representing sensor variables, telemetry, and environment metrics.
     * @return true if the rule condition evaluates to true, false otherwise.
     */
    boolean interpret(Map<String, Object> context);
}
