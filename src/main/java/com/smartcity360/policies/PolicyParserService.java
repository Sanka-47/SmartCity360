package com.smartcity360.policies;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Feature E: City Policy Parser Service.
 * Parses policy DSL expressions of format: "WHEN <condition> THEN <action>"
 */
@ApplicationScoped
public class PolicyParserService {

    private static final Pattern POLICY_PATTERN =
            Pattern.compile("WHEN\\s+(.+?)\\s+THEN\\s+(.+)", Pattern.CASE_INSENSITIVE);

    public ParsedPolicy parse(String dslExpression) {
        if (dslExpression == null || dslExpression.isBlank()) {
            throw new IllegalArgumentException("Policy expression cannot be empty");
        }

        Matcher matcher = POLICY_PATTERN.matcher(dslExpression.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid policy syntax. Expected: 'WHEN <condition> THEN <action>'");
        }

        String condition = matcher.group(1).trim();
        String action = matcher.group(2).trim();

        return new ParsedPolicy(condition, action, true);
    }

    public record ParsedPolicy(String condition, String action, boolean valid) {}
}
