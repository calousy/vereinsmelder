package org.meisl.vereinsmelder.data.mail;

import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.UserRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Confirms registrations and withdrawals to everybody who may act for the club. */
@Component
public class RegistrationMailListener {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private final MailService mails;
    private final UserRepository users;

    public RegistrationMailListener(MailService mails, UserRepository users) {
        this.mails = mails;
        this.users = users;
    }

    @Async
    @TransactionalEventListener
    public void send(RegistrationMail mail) {
        if (!mails.isConfigured()) {
            return;
        }
        String action = mail.registered() ? "gemeldet" : "abgemeldet";
        String subject = mail.teamName() + " " + action + ": " + mail.competitionName();
        StringBuilder text = new StringBuilder("Hallo,\n\ndie Mannschaft " + mail.teamName() + " wurde " + action + ".\n\n");
        text.append("Wettbewerb: ").append(mail.competitionName()).append('\n');
        if (mail.date() != null) {
            text.append("Datum: ").append(DATE.format(mail.date())).append('\n');
        }
        if (mail.venue() != null) {
            text.append("Ort: ").append(mail.venue()).append('\n');
        }
        if (mail.registrationEnd() != null) {
            text.append("Meldefrist: ").append(DATE_TIME.format(mail.registrationEnd())).append(" Uhr\n");
        }
        text.append(mail.registered() ? "Gemeldet" : "Abgemeldet").append(" von: ").append(mail.actorName())
                .append(mail.byAdmin() ? " (durch Admin)" : "").append('\n')
                .append("Zeitpunkt: ").append(DATE_TIME.format(mail.happenedAt())).append(" Uhr\n\n")
                .append("Zum Wettbewerb: ").append(mails.link("wettbewerb/" + mail.competitionId())).append("\n\n")
                .append("Diese Mail geht an alle Manager des Vereins.\nVereinsmelder\n");

        // One mail each, so that nobody sees the addresses of the others.
        for (String address : recipients(mail)) {
            mails.send(address, subject, text.toString());
        }
    }

    private Collection<String> recipients(RegistrationMail mail) {
        return users.findByManagerOf_Id(mail.clubId()).stream()
                .filter(user -> user.isApprovedFor(user.getManagerOf()))
                .map(User::getEmail).filter(email -> email != null && !email.isBlank())
                .collect(Collectors.toCollection(() -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)));
    }
}
