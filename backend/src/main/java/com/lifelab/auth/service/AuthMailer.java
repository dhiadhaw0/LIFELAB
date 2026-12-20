package com.lifelab.auth.service;

import com.lifelab.config.AuthProperties;
import com.lifelab.notification.service.EmailService;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/** Composes the transactional e-mails of the authentication flows. */
@Component
public class AuthMailer {

    private final EmailService email;
    private final AuthProperties props;

    public AuthMailer(EmailService email, AuthProperties props) {
        this.email = email;
        this.props = props;
    }

    public void sendVerification(String to, String displayName, String rawToken) {
        String link = link("/verify-email", rawToken);
        email.send(to, "Confirm your LIFELAB e-mail address", """
                Hi %s,

                Welcome to LIFELAB. Please confirm your e-mail address to activate your account:

                %s

                This link is valid for %d hours. If you did not create an account, you can ignore this message.
                """.formatted(displayName, link, props.verificationTokenTtl().toHours()));
    }

    public void sendAlreadyRegistered(String to) {
        email.send(to, "Someone tried to register with your e-mail", """
                Hi,

                Someone just tried to create a LIFELAB account with this e-mail address, but you already
                have one. If it was you, simply log in, or reset your password if you have forgotten it:

                %s/forgot-password

                If it was not you, no action is needed.
                """.formatted(props.frontendUrl()));
    }

    public void sendPasswordReset(String to, String displayName, String rawToken) {
        String link = link("/reset-password", rawToken);
        email.send(to, "Reset your LIFELAB password", """
                Hi %s,

                We received a request to reset your password. Choose a new one here:

                %s

                This link is valid for %d minutes and can be used once. If you did not ask for this,
                you can safely ignore this e-mail; your password has not changed.
                """.formatted(displayName, link, props.passwordResetTokenTtl().toMinutes()));
    }

    private String link(String path, String rawToken) {
        return UriComponentsBuilder.fromUriString(props.frontendUrl())
                .path(path)
                .queryParam("token", rawToken)
                .build()
                .toUriString();
    }
}
