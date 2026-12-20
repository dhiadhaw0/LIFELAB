package com.lifelab.support;

import com.lifelab.notification.service.EmailService;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Test double that records outgoing mail so tests can read one-time links. */
public class CapturingEmailService implements EmailService {

    public record Sent(String to, String subject, String body) {
    }

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private final List<Sent> sent = new CopyOnWriteArrayList<>();

    @Override
    public void send(String to, String subject, String textBody) {
        sent.add(new Sent(to, subject, textBody));
    }

    public List<Sent> to(String address) {
        return sent.stream().filter(s -> s.to().equalsIgnoreCase(address)).toList();
    }

    public Optional<Sent> lastTo(String address) {
        List<Sent> all = to(address);
        return all.isEmpty() ? Optional.empty() : Optional.of(all.get(all.size() - 1));
    }

    /** The raw token from the most recent e-mail to this address. */
    public String lastTokenTo(String address) {
        Sent mail = lastTo(address).orElseThrow(() -> new AssertionError("No e-mail sent to " + address));
        Matcher m = TOKEN.matcher(mail.body());
        if (!m.find()) {
            throw new AssertionError("No token link in e-mail: " + mail.body());
        }
        return m.group(1);
    }
}
