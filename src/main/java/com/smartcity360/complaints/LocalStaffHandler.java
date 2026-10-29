package com.smartcity360.complaints;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Concrete Handler: LocalStaffHandler (Tier 1)
 * Processes routine, low-severity complaints directly or delegates higher severities
 * to the department supervisor.
 */
public class LocalStaffHandler extends ComplaintHandler {

    private static final Logger LOGGER = Logger.getLogger(LocalStaffHandler.class.getName());

    @Override
    public void handleComplaint(Complaint complaint) {
        if (complaint == null) {
            return;
        }

        String severity = complaint.getSeverityLevel();
        if ("Low".equalsIgnoreCase(severity)) {
            LOGGER.log(Level.INFO, "LocalStaffHandler: Handling low-severity complaint from [{0}]: ''{1}''",
                    new Object[]{complaint.getCitizenName(), complaint.getDescription()});

            complaint.markResolved(
                    "Local Staff",
                    "Resolved directly by Local Staff: standard municipal guidance and service schedule provided."
            );
        } else if (nextHandler != null) {
            LOGGER.log(Level.INFO, "LocalStaffHandler: Severity is ''{0}'', escalating to Supervisor...", severity);
            nextHandler.handleComplaint(complaint);
        } else {
            LOGGER.log(Level.WARNING, "LocalStaffHandler: End of chain reached without resolution for complaint: {0}", complaint);
            complaint.setStatus("UNHANDLED");
        }
    }
}
