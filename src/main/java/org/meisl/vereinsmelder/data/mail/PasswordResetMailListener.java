package org.meisl.vereinsmelder.data.mail;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PasswordResetMailListener {

    private final MailService mails;

    public PasswordResetMailListener(MailService mails) {
        this.mails = mails;
    }

    @Async
    @TransactionalEventListener
    public void send(PasswordResetMail mail) {
        mails.send(mail.address(), "Neues Passwort für den Vereinsmelder", "Hallo " + mail.name() + ",\n\n"
                + "über diesen Link können Sie ein neues Passwort festlegen:\n"
                + mails.link("neues-passwort/" + mail.token()) + "\n\n"
                + "Der Link gilt eine Stunde und nur einmal.\n"
                + "Wenn Sie das nicht angefordert haben, können Sie diese Mail ignorieren.\n\nVereinsmelder\n");
    }
}
