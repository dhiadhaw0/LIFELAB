package com.lifelab.notification.service;

/** Outbound e-mail port. Implementations must not throw to callers: delivery failures are logged. */
public interface EmailService {
    void send(String to, String subject, String textBody);
}
