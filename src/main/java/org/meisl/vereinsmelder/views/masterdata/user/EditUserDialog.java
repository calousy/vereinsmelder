package org.meisl.vereinsmelder.views.masterdata.user;

import com.vaadin.flow.component.checkbox.CheckboxGroup;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import org.meisl.vereinsmelder.data.Role;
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
        usernameTf.setLabel("Benutzername");
        fl.add(usernameTf);
        firstnameTf.setLabel("Vorname");
        fl.add(firstnameTf);
        lastnameTf.setLabel("Nachname");
        fl.add(lastnameTf);
        email.setLabel("E-Mail");
        fl.add(email);
        fl.add(clubSelect);
        CheckboxGroup<Role> roleSelect = new CheckboxGroup<>("Rollen");
        roleSelect.setItems(Role.MANAGER, Role.SUPERMANAGER, Role.ADMIN);
        roleSelect.setItemLabelGenerator(role -> switch (role) {
            case MANAGER -> "Manager (darf melden)";
            case SUPERMANAGER -> "Super-Manager (gibt Benutzer frei)";
            default -> "Administrator";
        });
        fl.add(roleSelect);

        //PasswordField passwordField = new PasswordField();
        //fl.addFormItem(passwordField, "Passwort");

        setText(fl);

        Binder<User> userBinder = new Binder<>();
        userBinder.bind(usernameTf, User::getUsername, User::setUsername);
        userBinder.bind(firstnameTf, User::getFirstname, User::setFirstname);
        userBinder.bind(lastnameTf, User::getLastname, User::setLastname);
        userBinder.bind(email, User::getEmail, User::setEmail);
        userBinder.bind(clubSelect, User::getManagerOf, User::setManagerOf);
        userBinder.bind(roleSelect, EditUserDialog::editableRoles, EditUserDialog::setEditableRoles);
        //userBinder.bind(passwordField, User::getHashedPassword, User::setHashedPassword);

        userBinder.setBean(user);
    }

    private static final Set<Role> EDITABLE = EnumSet.of(Role.MANAGER, Role.SUPERMANAGER, Role.ADMIN);

    private static Set<Role> editableRoles(User user) {
        Set<Role> roles = user.getRoles() == null ? new HashSet<>() : new HashSet<>(user.getRoles());
        roles.retainAll(EDITABLE);
        return roles;
    }

    private static void setEditableRoles(User user, Set<Role> selected) {
        Set<Role> roles = user.getRoles() == null ? new HashSet<>() : new HashSet<>(user.getRoles());
        roles.removeAll(EDITABLE);
        roles.addAll(selected);
        user.setRoles(roles);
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
