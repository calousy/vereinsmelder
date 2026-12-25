package org.meisl.vereinsmelder.views.login;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.meisl.vereinsmelder.data.service.PasswordResetService;
import org.meisl.vereinsmelder.views.MainLayout;

@AnonymousAllowed
@PageTitle("Passwort vergessen")
@Route(value = "password", layout = MainLayout.class)
public class PasswordForgottenView extends VerticalLayout {

    public PasswordForgottenView(PasswordResetService resetService) {
        addClassNames("formular", "schmal");
        if (!resetService.isConfigured()) {
            add(new Paragraph("Bitte wenden Sie sich an den Administrator, um ein neues Passwort zu bekommen."));
            return;
        }
        TextField login = new TextField("Benutzername oder E-Mail");
        login.setWidth("min(24rem, 100%)");
        login.focus();
        Button send = new Button("Link anfordern", event -> {
            if (login.getValue().isBlank()) {
                login.setErrorMessage("Bitte ausfüllen.");
                login.setInvalid(true);
                return;
            }
            resetService.anfordern(login.getValue());
            // The same answer for every input: it must not reveal who has an account.
            removeAll();
            add(new Paragraph("Falls es dazu ein Konto mit E-Mail-Adresse gibt, ist jetzt eine Mail mit einem Link "
                    + "unterwegs. Der Link gilt eine Stunde."),
                    new Paragraph("Keine Mail bekommen? Sehen Sie im Spam-Ordner nach. Nach 5 Minuten können Sie "
                            + "eine neue anfordern."),
                    new RouterLink("Zur Anmeldung", LoginView.class));
        });
        send.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        send.addClickShortcut(Key.ENTER);
        add(new Paragraph("Wir schicken Ihnen einen Link, mit dem Sie ein neues Passwort festlegen können."),
                login, send);
    }
}
