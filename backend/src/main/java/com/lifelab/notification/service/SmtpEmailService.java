package com.lifelab.notification.service;

import com.lifelab.config.MailProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends asynchronously so the HTTP response time never depends on (or reveals) mail delivery,
 * which matters for flows that must not leak whether an address is registered.
 */
@Slf4j
@Service
public class SmtpEmailService implements EmailService {

    private final JavaMailSender mailSender;
    private final MailProperties props;

    public SmtpEmailService(JavaMailSender mailSender, MailProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    @Async
    @Override
    public void send(String to, String subject, String textBody) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(props.from());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(textBody);
            mailSender.send(message);
        } catch (Exception e) {
            // Never log the body: it contains one-time links.
            log.error("Failed to send e-mail '{}' to a user: {}", subject, e.getMessage());
        }
    }
}
