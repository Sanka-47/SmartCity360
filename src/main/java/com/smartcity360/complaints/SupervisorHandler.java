package com.smartcity360.complaints;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Concrete Handler: SupervisorHandler (Tier 2)
 * Processes moderate, medium-severity complaints requiring departmental intervention
 * or delegates high/critical complaints to the City Manager.
 */
public class SupervisorHandler extends ComplaintHandler {

    private static final Logger LOGGER = Logger.getLogger(SupervisorHandler.class.getName());

    @Override
    public void handleComplaint(Complaint complaint) {
        if (complaint == null) {
            return;
        }

        String severity = complaint.getSeverityLevel();
        if ("Medium".equalsIgnoreCase(severity)) {
            LOGGER.log(Level.INFO, "SupervisorHandler: Handling medium-severity complaint from [{0}]: ''{1}''",
                    new Object[]{complaint.getCitizenName(), complaint.getDescription()});

            complaint.markResolved(
                    "Supervisor",
                    "Resolved by Department Supervisor: field technical crew dispatched and repairs scheduled."
            );
        } else if (nextHandler != null) {
            LOGGER.log(Level.INFO, "SupervisorHandler: Severity is ''{0}'', escalating to City Manager...", severity);
            nextHandler.handleComplaint(complaint);
        } else {
            LOGGER.log(Level.WARNING, "SupervisorHandler: End of chain reached without resolution for complaint: {0}", complaint);
            complaint.setStatus("UNHANDLED");
        }
    }
}
