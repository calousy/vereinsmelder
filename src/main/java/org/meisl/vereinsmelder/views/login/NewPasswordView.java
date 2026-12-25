package org.meisl.vereinsmelder.views.login;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.meisl.vereinsmelder.components.Meldungen;
import org.meisl.vereinsmelder.data.service.PasswordResetService;
import org.meisl.vereinsmelder.views.MainLayout;

/** Target of the link in the mail. */
@AnonymousAllowed
@PageTitle("Neues Passwort")
@Route(value = "neues-passwort", layout = MainLayout.class)
public class NewPasswordView extends VerticalLayout implements HasUrlParameter<String> {

    private final PasswordResetService resetService;

    public NewPasswordView(PasswordResetService resetService) {
        this.resetService = resetService;
        addClassNames("formular", "schmal");
    }

    @Override
    public void setParameter(BeforeEvent event, String token) {
        removeAll();
        if (!resetService.istGueltig(token)) {
            add(new Paragraph("Dieser Link ist abgelaufen oder wurde schon benutzt."),
                    new RouterLink("Neuen Link anfordern", PasswordForgottenView.class));
            return;
        }
        PasswordField password = new PasswordField("Neues Passwort");
        PasswordField repeated = new PasswordField("Neues Passwort wiederholen");
        password.setWidth("min(24rem, 100%)");
        repeated.setWidth("min(24rem, 100%)");
        Button save = new Button("Speichern", click -> {
            if (!password.getValue().equals(repeated.getValue())) {
                repeated.setErrorMessage("nicht identisch");
                repeated.setInvalid(true);
                return;
            }
            if (Meldungen.versuchen(() -> resetService.einloesen(token, password.getValue()))) {
                Meldungen.erfolg("Passwort geändert. Sie können sich jetzt anmelden.");
                getUI().ifPresent(ui -> ui.navigate(LoginView.class));
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(password, repeated, save);
    }
}
