package com.smartcity360.complaints;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Concrete Handler: CityManagerHandler (Tier 3 / Executive Tier)
 * Processes high-severity complaints requiring municipal leadership, and flags
 * critical emergencies for executive escalation.
 */
public class CityManagerHandler extends ComplaintHandler {

    private static final Logger LOGGER = Logger.getLogger(CityManagerHandler.class.getName());

    @Override
    public void handleComplaint(Complaint complaint) {
        if (complaint == null) {
            return;
        }

        String severity = complaint.getSeverityLevel();
        if ("High".equalsIgnoreCase(severity)) {
            LOGGER.log(Level.INFO, "CityManagerHandler: Taking executive charge of high-severity complaint from [{0}]: ''{1}''",
                    new Object[]{complaint.getCitizenName(), complaint.getDescription()});

            complaint.markInProgress(
                    "City Manager",
                    "Under review by City Manager: high-priority municipal action team deployed."
            );
        } else if ("Critical".equalsIgnoreCase(severity)) {
            LOGGER.log(Level.SEVERE, "CityManagerHandler: EMERGENCY DETECTED! Critical complaint from [{0}]: ''{1}''. Escalating...",
                    new Object[]{complaint.getCitizenName(), complaint.getDescription()});

            complaint.markEscalated(
                    "City Manager",
                    "CRITICAL ESCALATION: Emergency municipal protocol activated by City Manager & Mayor's office."
            );
        } else if (nextHandler != null) {
            nextHandler.handleComplaint(complaint);
        } else {
            LOGGER.log(Level.WARNING, "CityManagerHandler: Unhandled complaint severity: {0}", severity);
            complaint.setStatus("UNHANDLED");
            complaint.setCurrentHandler("City Manager");
            complaint.setResolutionNotes("Uncategorized severity level. Under generic municipal review.");
        }
    }
}
