package com.smartcity360.reporting;

import java.io.Serializable;
import java.time.LocalDateTime;

public record ReportSummaryDto(
        long totalZones,
        long totalComplaints,
        long pendingComplaints,
        long totalStreetlights,
        LocalDateTime generatedAt
) implements Serializable {}
