package com.smartcity360.notifications;

import java.time.LocalDateTime;

/**
 * Municipal notification event fired via CDI event subsystem.
 */
public record NotificationEvent(
        String recipient,
        String subject,
        String message,
        String channel,
        LocalDateTime timestamp
) {
    public NotificationEvent(String recipient, String subject, String message, String channel) {
        this(recipient, subject, message, channel, LocalDateTime.now());
    }
}
