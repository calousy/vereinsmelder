package org.meisl.vereinsmelder.views;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.InputStreamDownloadHandler;
import com.vaadin.flow.theme.lumo.LumoUtility;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.NonNull;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.security.AuthenticatedUser;
import org.meisl.vereinsmelder.views.about.AboutView;
import org.meisl.vereinsmelder.views.competition.CompetitionsView;
import org.meisl.vereinsmelder.views.masterdata.club.ClubsView;
import org.meisl.vereinsmelder.views.masterdata.user.UsersView;
import org.meisl.vereinsmelder.views.masterdata.venue.VenuesView;
import org.meisl.vereinsmelder.views.myclub.MyClub;
import org.meisl.vereinsmelder.views.user.UserSettingsView;

/**
 * The main view is a top-level placeholder for other views.
 */
@AnonymousAllowed
public class MainLayout extends AppLayout implements AfterNavigationObserver {

    private H2 viewTitle;

    private final AuthenticatedUser authenticatedUser;
    private final AccessAnnotationChecker accessChecker;

    public MainLayout(AuthenticatedUser authenticatedUser, AccessAnnotationChecker accessChecker) {
        this.authenticatedUser = authenticatedUser;
        this.accessChecker = accessChecker;

        setPrimarySection(Section.DRAWER);
        addDrawerContent();
        addHeaderContent();
    }

    private void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Menu toggle");

        viewTitle = new H2();
        viewTitle.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);

        addToNavbar(true, toggle, viewTitle);
    }

    private void addDrawerContent() {
        var appName = new Span("Vereinsmelder");
        Style style = appName.getStyle();
        style.setFontWeight(Style.FontWeight.BOLD);
        style.setTextAlign(Style.TextAlign.CENTER);

        var header = new VerticalLayout(/*appLogo,*/ appName);
        header.setAlignItems(FlexComponent.Alignment.CENTER);

        Scroller scroller = new Scroller(createNavigation());

        addToDrawer(header, scroller, createFooter());
    }

    private SideNav createNavigation() {
        SideNav nav = new SideNav();

        if (accessChecker.hasAccess(CompetitionsView.class)) {
            nav.addItem(new SideNavItem("Wettbewerbe", CompetitionsView.class, VaadinIcon.GLOBE.create()));
        }

        authenticatedUser.get().ifPresent(u -> {
            Set<Role> roles = u.getRoles();
            if (MyClub.isAccessibleFor(u)) {
                nav.addItem(new SideNavItem("Mein Verein", MyClub.class, VaadinIcon.GROUP.create()));
            }
            if (roles.contains(Role.ADMIN)) {
                SideNavItem stammdaten = new SideNavItem("Stammdaten");
                nav.addItem(stammdaten);
                stammdaten.addItem(new SideNavItem("Benutzer", UsersView.class, VaadinIcon.USERS.create()));
                stammdaten.addItem(new SideNavItem("Vereine", ClubsView.class, VaadinIcon.FLAG.create()));
                stammdaten.addItem(new SideNavItem("Orte", VenuesView.class, VaadinIcon.MAP_MARKER.create()));
            }
        });

        if (accessChecker.hasAccess(AboutView.class)) {
            nav.addItem(new SideNavItem("About", AboutView.class, VaadinIcon.FILE.create()));

        }
        return nav;
    }

    private Footer createFooter() {
        Footer layout = new Footer();

        Optional<User> maybeUser = authenticatedUser.get();
        if (maybeUser.isPresent()) {
            User user = maybeUser.get();

            Avatar avatar = getAvatar(user);

            MenuBar userMenu = new MenuBar();
            userMenu.setThemeName("tertiary-inline contrast");

            MenuItem userName = userMenu.addItem("");
            Div div = new Div();
            div.add(avatar);
            div.add(user.getName());
            div.add(new Icon("lumo", "dropdown"));
            div.getElement().getStyle().set("display", "flex");
            div.getElement().getStyle().set("align-items", "center");
            div.getElement().getStyle().set("gap", "var(--lumo-space-s)");
            userName.add(div);
            SubMenu subMenu = userName.getSubMenu();
            subMenu.addItem("Einstellungen", e -> getUI()
                    .ifPresent(ui -> ui.navigate(UserSettingsView.class)));
            subMenu.addItem("Abmelden", e -> {
                authenticatedUser.logout();
            });

            layout.add(userMenu);
        } else {
            Anchor loginLink = new Anchor("login", "Anmelden");
            Anchor registerLink = new Anchor("register", "Jetzt registrieren!");
            registerLink.setClassName(LumoUtility.FontSize.XSMALL);
            layout.add(loginLink, registerLink);
        }

        return layout;
    }

    private static @NonNull Avatar getAvatar(User user) {
        Avatar avatar = new Avatar(user.getName());
        InputStreamDownloadHandler inputStreamDownloadHandler = DownloadHandler.fromInputStream(event -> {
            byte[] profilePicture = user.getProfilePicture();
            return new DownloadResponse(new ByteArrayInputStream(profilePicture),
                    "profile-pic", "application/pdf", profilePicture.length);
        }, "monthly-report.pdf");
        if (user.getProfilePicture() != null) {
            avatar.setImageHandler(inputStreamDownloadHandler);
        }
        avatar.setThemeName("xsmall");
        avatar.getElement().setAttribute("tabindex", "-1");
        return avatar;
    }

    private String getCurrentPageTitle() {
        PageTitle title = getContent().getClass().getAnnotation(PageTitle.class);
        return title == null ? "" : title.value();
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        viewTitle.setText(getCurrentPageTitle());
    }
}
