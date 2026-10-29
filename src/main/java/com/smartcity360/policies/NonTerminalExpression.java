package com.smartcity360.policies;

import java.util.Map;
import java.util.Objects;

/**
 * Feature E: Interpreter Pattern - NonTerminalExpression
 * Composite AST node that combines two expressions using logical conjunctions (AND, OR).
 * Evaluates recursively across child subtrees in the Abstract Syntax Tree.
 */
public class NonTerminalExpression implements Expression {

    private final Expression leftExpression;
    private final Expression rightExpression;
    private final String operator; // "AND", "OR"

    public NonTerminalExpression(Expression leftExpression, String operator, Expression rightExpression) {
        this.leftExpression = Objects.requireNonNull(leftExpression, "leftExpression must not be null");
        this.operator = Objects.requireNonNull(operator, "operator must not be null").trim().toUpperCase();
        this.rightExpression = Objects.requireNonNull(rightExpression, "rightExpression must not be null");

        if (!"AND".equals(this.operator) && !"OR".equals(this.operator)) {
            throw new IllegalArgumentException("Unsupported logical operator: '" + operator + "'. Must be 'AND' or 'OR'.");
        }
    }

    @Override
    public boolean interpret(Map<String, Object> context) {
        return switch (operator) {
            case "AND" -> leftExpression.interpret(context) && rightExpression.interpret(context);
            case "OR" -> leftExpression.interpret(context) || rightExpression.interpret(context);
            default -> throw new UnsupportedOperationException("Unsupported logical operator in AST: " + operator);
        };
    }

    public Expression getLeftExpression() {
        return leftExpression;
    }

    public Expression getRightExpression() {
        return rightExpression;
    }

    public String getOperator() {
        return operator;
    }

    @Override
    public String toString() {
        return "(" + leftExpression + " " + operator + " " + rightExpression + ")";
    }
}
