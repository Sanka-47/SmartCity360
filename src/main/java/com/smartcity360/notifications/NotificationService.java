package com.smartcity360.notifications;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service listening to domain events and dispatching citizen alerts / SMS / emails.
 */
@ApplicationScoped
public class NotificationService {

    private static final Logger LOGGER = Logger.getLogger(NotificationService.class.getName());

    public void onNotificationEvent(@Observes NotificationEvent event) {
        LOGGER.log(Level.INFO, "DISPATCHING NOTIFICATION via [{0}] to [{1}]: {2} - {3}",
                new Object[]{event.channel(), event.recipient(), event.subject(), event.message()});
    }
}
