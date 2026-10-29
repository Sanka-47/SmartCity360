package com.smartcity360.policies;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.Serializable;
import java.util.*;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Feature E: PolicyInterpreterService
 * ApplicationScoped service that parses DSL policy expressions into an AST of Expression nodes
 * (NonTerminalExpression and TerminalExpression) and interprets real-time sensor data telemetry.
 */
@ApplicationScoped
public class PolicyInterpreterService implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(PolicyInterpreterService.class.getName());

    private static final Pattern WHEN_THEN_PATTERN =
            Pattern.compile("^\\s*WHEN\\s+(.+?)\\s+THEN\\s+(.+)$", Pattern.CASE_INSENSITIVE);

    @Inject
    private PolicyRuleRepository repository;

    public PolicyInterpreterService() {
    }

    public PolicyInterpreterService(PolicyRuleRepository repository) {
        this.repository = repository;
    }

    /**
     * Parses a policy DSL string and builds an Abstract Syntax Tree (AST) composed of
     * NonTerminalExpression (AND, OR) and TerminalExpression (leaf comparisons).
     *
     * @param dslExpression Raw DSL string (e.g. "noise_level > 70 AND hour >= 22" or "WHEN x > 10 THEN alert()")
     * @return Root Expression node of the AST
     */
    public Expression buildExpressionTree(String dslExpression) {
        if (dslExpression == null || dslExpression.isBlank()) {
            throw new IllegalArgumentException("Policy expression cannot be empty");
        }

        String conditionPart = extractCondition(dslExpression.trim());
        return parseExpression(conditionPart);
    }

    /**
     * Evaluates a named policy rule stored in the database against real-time sensor readings.
     *
     * @param ruleName Unique identifier of the stored policy rule
     * @param sensorContext Key-value map representing sensor telemetry metrics
     * @return PolicyEvaluationResult detailing trigger status and evaluation explanation
     */
    public PolicyEvaluationResult evaluateRule(String ruleName, Map<String, Object> sensorContext) {
        PolicyRuleEntity rule = repository.findByRuleName(ruleName)
                .orElseThrow(() -> new IllegalArgumentException("Policy rule not found with name: " + ruleName));

        return evaluateExpressionInternal(rule.getRuleName(), rule.getRuleExpression(), sensorContext);
    }

    /**
     * Evaluates an arbitrary ad-hoc DSL expression against sensor telemetry.
     *
     * @param expression Ad-hoc DSL expression to parse and evaluate
     * @param sensorContext Key-value map representing sensor telemetry metrics
     * @return PolicyEvaluationResult detailing trigger status and evaluation explanation
     */
    public PolicyEvaluationResult evaluateExpression(String expression, Map<String, Object> sensorContext) {
        return evaluateExpressionInternal("CUSTOM_EVALUATION", expression, sensorContext);
    }

    /**
     * Evaluates all stored policy rules in the database against current sensor telemetry.
     *
     * @param sensorContext Key-value map of sensor readings
     * @return List of evaluation outcomes for every rule
     */
    public List<PolicyEvaluationResult> evaluateAllRules(Map<String, Object> sensorContext) {
        List<PolicyRuleEntity> rules = repository.findAll();
        List<PolicyEvaluationResult> results = new ArrayList<>(rules.size());

        for (PolicyRuleEntity rule : rules) {
            try {
                results.add(evaluateExpressionInternal(rule.getRuleName(), rule.getRuleExpression(), sensorContext));
            } catch (Exception e) {
                LOGGER.warning("Failed to evaluate rule [" + rule.getRuleName() + "]: " + e.getMessage());
                results.add(new PolicyEvaluationResult(
                        rule.getRuleName(),
                        rule.getRuleExpression(),
                        sensorContext,
                        false,
                        "ERROR",
                        "Evaluation Error: " + e.getMessage()
                ));
            }
        }
        return Collections.unmodifiableList(results);
    }

    // Database CRUD Operations

    public List<PolicyRuleEntity> getAllRules() {
        return repository.findAll();
    }

    public Optional<PolicyRuleEntity> getRuleById(Long id) {
        return repository.findById(id);
    }

    public PolicyRuleEntity saveRule(String ruleName, String expression, String description) {
        // Validate expression syntax prior to persisting
        buildExpressionTree(expression);

        PolicyRuleEntity entity = new PolicyRuleEntity(ruleName.trim(), expression.trim(), description);
        return repository.save(entity);
    }

    public boolean deleteRule(Long id) {
        return repository.deleteById(id);
    }

    // -------------------------------------------------------------------------
    // Internal AST Parsing Logic (Recursive Descent with Precedence)
    // -------------------------------------------------------------------------

    private PolicyEvaluationResult evaluateExpressionInternal(String ruleName, String rawExpression,
                                                              Map<String, Object> sensorContext) {
        String action = extractAction(rawExpression);
        Expression ast = buildExpressionTree(rawExpression);

        boolean triggered = ast.interpret(sensorContext);

        String explanation = triggered
                ? String.format("Rule [%s] TRIGGERED. Telemetry values matched condition: %s", ruleName, ast)
                : String.format("Rule [%s] NOT TRIGGERED. Telemetry values did not satisfy condition: %s", ruleName, ast);

        LOGGER.info(() -> String.format(
                "Evaluated [%s]: Triggered=%s | AST: %s | Telemetry: %s",
                ruleName, triggered, ast, sensorContext
        ));

        return new PolicyEvaluationResult(ruleName, rawExpression, sensorContext, triggered, action, explanation);
    }

    private String extractCondition(String expr) {
        Matcher matcher = WHEN_THEN_PATTERN.matcher(expr);
        if (matcher.matches()) {
            return matcher.group(1).trim();
        }
        return expr;
    }

    private String extractAction(String expr) {
        Matcher matcher = WHEN_THEN_PATTERN.matcher(expr.trim());
        if (matcher.matches()) {
            return matcher.group(2).trim();
        }
        return "TRIGGER_ACTION";
    }

    /**
     * Level 1 (Lowest Precedence): Split by 'OR' outside of parentheses.
     */
    private Expression parseExpression(String expr) {
        String trimmed = expr.trim();
        if (isEnclosedInParens(trimmed)) {
            return parseExpression(trimmed.substring(1, trimmed.length() - 1));
        }

        int orIndex = findTopLevelOperator(trimmed, "OR");
        if (orIndex != -1) {
            String leftPart = trimmed.substring(0, orIndex).trim();
            String rightPart = trimmed.substring(orIndex + 2).trim();
            return new NonTerminalExpression(parseExpression(leftPart), "OR", parseExpression(rightPart));
        }

        return parseAndExpression(trimmed);
    }

    /**
     * Level 2 (Higher Precedence): Split by 'AND' outside of parentheses.
     */
    private Expression parseAndExpression(String expr) {
        String trimmed = expr.trim();
        if (isEnclosedInParens(trimmed)) {
            return parseExpression(trimmed.substring(1, trimmed.length() - 1));
        }

        int andIndex = findTopLevelOperator(trimmed, "AND");
        if (andIndex != -1) {
            String leftPart = trimmed.substring(0, andIndex).trim();
            String rightPart = trimmed.substring(andIndex + 3).trim();
            return new NonTerminalExpression(parseAndExpression(leftPart), "AND", parseAndExpression(rightPart));
        }

        return parsePrimaryExpression(trimmed);
    }

    /**
     * Level 3 (Primary / Atom): Parenthesized expression or leaf TerminalExpression.
     */
    private Expression parsePrimaryExpression(String expr) {
        String trimmed = expr.trim();
        if (isEnclosedInParens(trimmed)) {
            return parseExpression(trimmed.substring(1, trimmed.length() - 1));
        }
        return TerminalExpression.parse(trimmed);
    }

    private int findTopLevelOperator(String expr, String op) {
        int parenDepth = 0;
        int opLen = op.length();
        int n = expr.length();

        for (int i = 0; i <= n - opLen; i++) {
            char c = expr.charAt(i);
            if (c == '(') {
                parenDepth++;
            } else if (c == ')') {
                parenDepth--;
            } else if (parenDepth == 0) {
                if (expr.regionMatches(true, i, op, 0, opLen)) {
                    boolean boundaryBefore = (i == 0 || Character.isWhitespace(expr.charAt(i - 1)) || expr.charAt(i - 1) == ')');
                    boolean boundaryAfter = (i + opLen == n || Character.isWhitespace(expr.charAt(i + opLen)) || expr.charAt(i + opLen) == '(');
                    if (boundaryBefore && boundaryAfter) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    private boolean isEnclosedInParens(String s) {
        if (!s.startsWith("(") || !s.endsWith(")")) {
            return false;
        }
        int depth = 0;
        for (int i = 0; i < s.length() - 1; i++) {
            char c = s.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return false;
                }
            }
        }
        return depth == 1;
    }
}
