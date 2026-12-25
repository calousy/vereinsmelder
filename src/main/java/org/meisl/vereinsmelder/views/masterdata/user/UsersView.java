package org.meisl.vereinsmelder.views.masterdata.user;

import java.util.Set;
import org.meisl.vereinsmelder.data.Role;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.provider.CallbackDataProvider;
import com.vaadin.flow.data.provider.DataProvider;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.ClubService;
import org.meisl.vereinsmelder.data.service.UserService;
import org.meisl.vereinsmelder.views.MainLayout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import jakarta.annotation.security.RolesAllowed;
import org.springframework.data.domain.Sort;

import java.util.List;

@PageTitle("Stammdaten - Benutzer")
@Route(value = "stammdaten/benutzer", layout = MainLayout.class)
@RolesAllowed("ADMIN")
public class UsersView extends VerticalLayout {

    private final Grid<User> grid;
    private final UserService userService;
    private final ClubService clubService;

    public UsersView(@Autowired UserService userService, ClubService clubService) {
        this.userService = userService;
        this.clubService = clubService;

        grid = new Grid<>();
        grid.addColumn(User::getUsername).setHeader("Benutzername").setAutoWidth(true);
        grid.addColumn(User::getName).setHeader("Name").setAutoWidth(true);
        grid.addColumn(User::getEmail).setHeader("E-Mail").setAutoWidth(true);
        grid.addComponentColumn(UsersView::createRoles).setHeader("Rollen").setAutoWidth(true);
        grid.addColumn(User::getManagerOf).setHeader("Verein").setAutoWidth(true);
        grid.addComponentColumn(user -> {
            Button button = new Button(VaadinIcon.EDIT.create());
            button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            button.addClickListener(listener -> editUser(user));
            return button;
        }).setFlexGrow(0).setAutoWidth(true);
        grid.addComponentColumn(user -> {
            Button button = new Button(VaadinIcon.TRASH.create());
            button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
            return button;
        }).setFlexGrow(0).setAutoWidth(true);

        Button addButton = new Button("Benutzer anlegen", VaadinIcon.PLUS.create());
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        addButton.addClickListener(event -> editUser(new User()));

        setSizeFull();
        add(addButton, grid);
        expand(grid);

        CallbackDataProvider<User, Void> objectVoidCallbackDataProvider = DataProvider.fromCallbacks(query ->
                        userService.list(PageRequest.of(query.getPage(), query.getPageSize())).get(),
                query -> userService.count());

        grid.setItems(objectVoidCallbackDataProvider);
    }

    /** Every user has the role USER, so it says nothing. */
    private static Div createRoles(User user) {
        Div badges = new Div();
        badges.addClassName("abzeichen");
        Set<Role> roles = user.getRoles() == null ? Set.of() : user.getRoles();
        roles.stream().filter(role -> role != Role.USER).sorted().map(role -> new Badge(switch (role) {
            case MANAGER -> "Manager";
            case SUPERMANAGER -> "Super-Manager";
            case ADMIN -> "Administrator";
            default -> role.name();
        })).forEach(badges::add);
        return badges;
    }

    private void editUser(User user) {
        List<Club> clubList = clubService.list(Pageable.unpaged(Sort.by("name"))).stream().toList();
        EditUserDialog dialog = new EditUserDialog(user, clubService);
        dialog.addConfirmListener(listener -> {
            userService.update(dialog.getUser());
            grid.getDataProvider().refreshAll();
        });
        dialog.open();
    }
}
