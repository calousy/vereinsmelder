package org.meisl.vereinsmelder.views.user;

import org.meisl.vereinsmelder.components.Meldungen;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.function.ValueProvider;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.PlayerAccount;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.SpielerkontoService;
import org.meisl.vereinsmelder.data.service.UserService;
import org.meisl.vereinsmelder.data.service.exception.WrongPasswordException;
import org.meisl.vereinsmelder.security.AuthenticatedUser;
import org.meisl.vereinsmelder.views.MainLayout;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.security.PermitAll;

import java.util.Optional;

@PermitAll
@PageTitle("Benutzereinstellungen")
@Route(value = "user-settings", layout = MainLayout.class)
public class UserSettingsView extends VerticalLayout {

    private final Binder<User> userBinder = new Binder<>();
    private final AuthenticatedUser authenticatedUser;
    private final UserService userService;

    private final TabSheet tabSheet = new TabSheet();

    public UserSettingsView(@Autowired AuthenticatedUser authenticatedUser,
                            UserService userService, SpielerkontoService spielerkontoService) {
        this.authenticatedUser = authenticatedUser;
        this.userService = userService;

        User user = authenticatedUser.get().get();

        tabSheet.add("Einstellungen", getSettingsForm(user));
        tabSheet.add("Passwort ändern", getPasswordForm(user));
        tabSheet.add("Spielerkonto", getPlayerForm(user, spielerkontoService));
        tabSheet.setWidthFull();
        addClassName("formular");
        add(tabSheet);
    }

    private VerticalLayout getSettingsForm(User user) {
        FormLayout fl = new FormLayout();
        TextField usernameTf = new TextField();
        TextField firstnameTf = new TextField();
        TextField lastnameTf = new TextField();
        EmailField email = new EmailField();
        TextField clubSelect = new TextField();
        fl.setColspan(usernameTf, 2);
        usernameTf.setLabel("Benutzername");
        fl.add(usernameTf);
        firstnameTf.setLabel("Vorname");
        fl.add(firstnameTf);
        lastnameTf.setLabel("Nachname");
        fl.add(lastnameTf);
        email.setLabel("E-Mail");
        fl.add(email);
        clubSelect.setLabel("Mein Verein");
        fl.add(clubSelect);

        Button saveButton = new Button("Speichern", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(listener -> {
            if (Meldungen.versuchen(() -> userService.updateProfile(user.getId(), user.getFirstname(),
                    user.getLastname(), user.getEmail()))) {
                Meldungen.erfolg("Gespeichert.");
            }
        });

        Button resetButton = new Button("Zurücksetzen");
        resetButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        resetButton.addClickListener(listener -> {
            Optional<User> loadedUser = userService.get(user.getId());
            loadedUser.ifPresent(userBinder::setBean);
        });

        userBinder.bindReadOnly(usernameTf, User::getUsername);
        userBinder.bind(firstnameTf, User::getFirstname, User::setFirstname);
        userBinder.bind(lastnameTf, User::getLastname, User::setLastname);
        userBinder.bind(email, User::getEmail, User::setEmail);
        userBinder.bindReadOnly(clubSelect, ((ValueProvider<User, String>) user1 -> {
            Club managerOf = user1.getManagerOf();
            return managerOf != null ? managerOf.getName() : "";
        }));

        userBinder.setBean(user);

        return new VerticalLayout(fl, new HorizontalLayout(resetButton, saveButton));
    }

    private VerticalLayout getPlayerForm(User user, SpielerkontoService service) {
        Paragraph status = new Paragraph();
        Runnable refresh = () -> status.setText(service.spieler(user)
                .map(player -> "Bestätigt: Sie sind " + player.getName() + ". Bewerben können Sie sich beim Wettbewerb.")
                .orElseGet(() -> service.konto(user).isPresent()
                        ? "Wartet auf die Bestätigung durch einen Manager Ihres Vereins."
                        : "Mit Ihrer Passnummer können Sie sich um einen Platz auf der Startkarte bewerben, sobald Ihr "
                                + "Verein sie bestätigt hat."));
        TextField passNumber = new TextField("Passnummer");
        passNumber.setMaxLength(50);
        passNumber.setValue(service.konto(user).map(PlayerAccount::getPassNumber).orElse(""));
        Button save = new Button("Speichern", VaadinIcon.CHECK.create(), event -> {
            if (Meldungen.versuchen(() -> service.beantragen(user.getId(), passNumber.getValue()))) {
                Meldungen.erfolg("Gespeichert.");
                refresh.run();
            }
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        refresh.run();
        return new VerticalLayout(status, passNumber, save);
    }

    private VerticalLayout getPasswordForm(User user) {
        PasswordField passwordField = new PasswordField();
        PasswordField newPasswordField1 = new PasswordField();
        PasswordField newPasswordField2 = new PasswordField();
        FormLayout fl = new FormLayout();
        passwordField.setLabel("Altes Passwort");
        fl.add(passwordField, 2);
        newPasswordField1.setLabel("Neues Passwort");
        fl.add(newPasswordField1);
        newPasswordField2.setLabel("Neues Passwort wiederholen");
        fl.add(newPasswordField2);

        passwordField.setRequired(true);
        newPasswordField1.setRequired(true);
        newPasswordField2.setRequired(true);

        Button saveButton = new Button("Speichern", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(listener -> {
            passwordField.setInvalid(false);
            newPasswordField1.setInvalid(false);
            newPasswordField2.setInvalid(false);
            if (newPasswordField1.isEmpty()) {
                newPasswordField1.setErrorMessage("Neues Passwort darf nicht leer sein");
                newPasswordField1.setInvalid(true);
                return;
            }
            if (!newPasswordField1.getValue().equals(newPasswordField2.getValue())) {
                newPasswordField2.setErrorMessage("nicht identisch");
                newPasswordField2.setInvalid(true);
                return;
            }
            try {
                User stored = userService.changePassword(user.getId(), passwordField.getValue(),
                        newPasswordField1.getValue());
                // The settings tab saves this object, it must not bring back the old hash
                user.setHashedPassword(stored.getHashedPassword());
            } catch (WrongPasswordException e) {
                passwordField.setErrorMessage(e.getMessage());
                passwordField.setInvalid(true);
                return;
            }
            passwordField.clear();
            newPasswordField1.clear();
            newPasswordField2.clear();
            // clear() triggers the required check, the empty fields are no mistake here
            passwordField.setInvalid(false);
            newPasswordField1.setInvalid(false);
            newPasswordField2.setInvalid(false);
            Notification.show("Passwort geändert.", 4000, Notification.Position.BOTTOM_START)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });

        Button resetButton = new Button("Zurücksetzen");
        resetButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        resetButton.addClickListener(listener -> {
            Optional<User> loadedUser = userService.get(user.getId());
            loadedUser.ifPresent(userBinder::setBean);
        });

        return new VerticalLayout(fl, saveButton);
    }
}
