package com.smartcity360.policies;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Policies: Policy Parser Service Tests")
class PolicyParserServiceTest {

    private PolicyParserService parserService;

    @BeforeEach
    void setUp() {
        parserService = new PolicyParserService();
    }

    @Test
    @DisplayName("Should parse valid WHEN ... THEN ... DSL expression")
    void testParseValidPolicy() {
        String expression = "WHEN grid.load > 85% THEN dim_streetlights(50)";
        PolicyParserService.ParsedPolicy result = parserService.parse(expression);

        assertNotNull(result);
        assertTrue(result.valid());
        assertEquals("grid.load > 85%", result.condition());
        assertEquals("dim_streetlights(50)", result.action());
    }

    @Test
    @DisplayName("Should throw exception for malformed DSL syntax")
    void testParseInvalidPolicySyntax() {
        assertThrows(IllegalArgumentException.class, () -> parserService.parse("IF grid.load > 85% THEN dim()"));
        assertThrows(IllegalArgumentException.class, () -> parserService.parse(""));
        assertThrows(IllegalArgumentException.class, () -> parserService.parse(null));
    }
}
