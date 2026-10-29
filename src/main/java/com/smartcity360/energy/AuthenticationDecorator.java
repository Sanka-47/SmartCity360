package com.smartcity360.energy;

/**
 * Concrete Decorator: AuthenticationDecorator
 * Validates authentication tokens and headers in the telemetry data stream.
 */
public class AuthenticationDecorator extends DataStreamDecorator {

    public static final String DEFAULT_AUTH_TOKEN = "CITY360_ENERGY_STREAM_TOKEN_2026";
    public static final String AUTH_PREFIX = "AUTH:";
    public static final String AUTH_DELIMITER = "|";

    private final String expectedToken;

    public AuthenticationDecorator(DataStream wrappedStream) {
        this(wrappedStream, DEFAULT_AUTH_TOKEN);
    }

    public AuthenticationDecorator(DataStream wrappedStream, String expectedToken) {
        super(wrappedStream);
        this.expectedToken = (expectedToken != null && !expectedToken.isBlank())
                ? expectedToken
                : DEFAULT_AUTH_TOKEN;
    }

    @Override
    public void writeStream(String data) {
        if (data == null || data.isBlank()) {
            throw new SecurityException("Authentication failed: Stream data cannot be empty");
        }

        String payload = data;

        // Check if data contains an explicit AUTH header (e.g. AUTH:token|payload)
        if (data.startsWith(AUTH_PREFIX)) {
            int delimiterIndex = data.indexOf(AUTH_DELIMITER);
            if (delimiterIndex == -1) {
                throw new SecurityException("Authentication failed: Malformed AUTH header in telemetry stream");
            }
            String token = data.substring(AUTH_PREFIX.length(), delimiterIndex).trim();
            if (!isValidToken(token)) {
                throw new SecurityException("Authentication failed: Invalid authentication token '" + token + "'");
            }
            payload = data.substring(delimiterIndex + 1);
        } else {
            // Headerless data must match expectedToken directly
            if (!isValidToken(expectedToken)) {
                throw new SecurityException("Authentication failed: Telemetry security credentials not authorized");
            }
        }

        super.writeStream(payload);
    }

    @Override
    public String readStream() {
        return super.readStream();
    }

    public boolean isValidToken(String token) {
        return token != null && !token.isBlank() && token.equals(expectedToken);
    }

    public String getExpectedToken() {
        return expectedToken;
    }
}
