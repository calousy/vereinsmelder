package org.meisl.vereinsmelder.data.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** Sends plain text mails. Does nothing while no mail server is set up. */
@Service
public class MailService {

    private static final Logger LOG = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String host;
    private final String from;
    private final String baseUrl;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${spring.mail.host:}") String host,
                       @Value("${app.mail.from:}") String from,
                       @Value("${app.base-url:}") String baseUrl) {
        this.sender = sender;
        this.host = host;
        this.from = from;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public boolean isConfigured() {
        return !host.isBlank() && !from.isBlank() && !baseUrl.isBlank();
    }

    /** Always built from the setting: the address of a request can be forged. */
    public String link(String path) {
        return baseUrl + "/" + path;
    }

    /** A failure is logged, never thrown: what the mail reports has already happened. */
    public void send(String to, String subject, String text) {
        if (!isConfigured()) {
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject.replaceAll("\\s+", " "));
        message.setText(text);
        try {
            sender.getObject().send(message);
        } catch (MailException e) {
            LOG.error("Mail \"{}\" could not be sent", message.getSubject(), e);
        }
    }
}
