package org.meisl.vereinsmelder.views.masterdata.user;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import org.jspecify.annotations.NonNull;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.ClubService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.UUID;

public class EditUserDialog extends ConfirmDialog {

    private final User user;

    public User getUser() {
        return user;
    }

    public EditUserDialog(User user, ClubService clubService) {
        this.user = user;

        setCancelable(true);

        UUID id = user.getId();
        boolean isNewUser = id == null;
        setHeader(isNewUser ? "Benutzer erstellen" : "Benutzer bearbeiten");

        FormLayout fl = new FormLayout();
        TextField usernameTf = new TextField();
        TextField firstnameTf = new TextField();
        TextField lastnameTf = new TextField();
        EmailField email = new EmailField();
        ComboBox<Club> clubSelect = getClubComboBox(clubService);
        fl.addFormItem(usernameTf, "Benutzername");
        fl.addFormItem(firstnameTf, "Vorname");
        fl.addFormItem(lastnameTf, "Nachname");
        fl.addFormItem(email, "E-Mail");
        fl.add(clubSelect);

        //PasswordField passwordField = new PasswordField();
        //fl.addFormItem(passwordField, "Passwort");

        setText(fl);

        Binder<User> userBinder = new Binder<>();
        userBinder.bind(usernameTf, User::getUsername, User::setUsername);
        userBinder.bind(firstnameTf, User::getFirstname, User::setFirstname);
        userBinder.bind(lastnameTf, User::getLastname, User::setLastname);
        userBinder.bind(email, User::getEmail, User::setEmail);
        userBinder.bind(clubSelect, User::getManagerOf, User::setManagerOf);
        //userBinder.bind(passwordField, User::getHashedPassword, User::setHashedPassword);

        userBinder.setBean(user);
    }

    private static @NonNull ComboBox<Club> getClubComboBox(ClubService clubService) {
        ComboBox<Club> clubSelect = new ComboBox<>();
        clubSelect.setLabel("Verein");
        clubSelect.setItemsWithFilterConverter(query -> {
            String filterValue = query.getFilter().orElse("");
            return clubService.findByContainsName(filterValue, PageRequest.of(query.getPage(), query.getPageSize(), Sort.by("name"))).stream();
        }, textFilter -> {
            if ((textFilter == null) || textFilter.isEmpty()) {
                return null;
            }
            try {
                return textFilter;
            } catch (Exception e) {
                return null;
            }
        });
        clubSelect.setItemLabelGenerator(Club::getName);
        return clubSelect;
    }
}
