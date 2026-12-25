package org.meisl.vereinsmelder.views.competition;

import org.meisl.vereinsmelder.components.Abzeichen;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.theme.lumo.LumoUtility;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.components.ClubSelectionDialog;
import org.meisl.vereinsmelder.components.LineupDialog;
import org.meisl.vereinsmelder.components.Meldungen;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.RegistrationEvent;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.meisl.vereinsmelder.data.service.BewerbungService;
import org.meisl.vereinsmelder.data.service.BewerbungService.Bewerbung;
import org.meisl.vereinsmelder.data.service.ClubService;
import org.meisl.vereinsmelder.data.service.CompetitionService;
import org.meisl.vereinsmelder.data.service.HistoryService;
import org.meisl.vereinsmelder.data.service.LineupService;
import org.meisl.vereinsmelder.data.service.MelderService;
import org.meisl.vereinsmelder.data.service.PlayerService;
import org.meisl.vereinsmelder.data.service.SpielerkontoService;
import org.meisl.vereinsmelder.data.service.VenueService;
import org.meisl.vereinsmelder.security.AuthenticatedUser;
import org.meisl.vereinsmelder.views.MainLayout;

@PageTitle("Wettbewerb")
@Route(value = "wettbewerb", layout = MainLayout.class)
@AnonymousAllowed
public class CompetitionView extends VerticalLayout implements HasUrlParameter<String> {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final AuthenticatedUser authenticatedUser;
    private final CompetitionService competitionService;
    private final ClubService clubService;
    private final MelderService melderService;
    private final LineupService lineupService;
    private final PlayerService playerService;
    private final HistoryService historyService;
    private final BewerbungService bewerbungService;
    private final SpielerkontoService spielerkontoService;
    private final VenueService venueService;

    private Competition competition;

    public CompetitionView(AuthenticatedUser authenticatedUser, CompetitionService competitionService,
                           ClubService clubService, MelderService melderService, LineupService lineupService,
                           PlayerService playerService, HistoryService historyService, VenueService venueService,
                           BewerbungService bewerbungService, SpielerkontoService spielerkontoService) {
        this.bewerbungService = bewerbungService;
        this.spielerkontoService = spielerkontoService;
        this.authenticatedUser = authenticatedUser;
        this.competitionService = competitionService;
        this.clubService = clubService;
        this.melderService = melderService;
        this.lineupService = lineupService;
        this.playerService = playerService;
        this.historyService = historyService;
        this.venueService = venueService;
    }

    @Override
    public void setParameter(BeforeEvent beforeEvent, String uuid) {
        load(UUID.fromString(uuid));
    }

    /** Builds the page anew, so that it always shows what the user may do right now. */
    private void load(UUID id) {
        competition = competitionService.get(id).orElseThrow();
        User user = currentUser();
        List<Team> teams = lineupService.teams(id);

        removeAll();
        Div header = createHeader(user);
        add(header);
        if (user != null) {
            addIfFilled(header, createActions(user, teams));
            spielerkontoService.spieler(user).ifPresent(player -> addIfFilled(header, createApplication(player)));
        }
        H3 teamsTitle = new H3("Gemeldete Mannschaften (" + teams.size() + ")");
        Span hint = new Span("Keine Startliste!");
        hint.addClassNames(LumoUtility.TextColor.SECONDARY, LumoUtility.FontSize.SMALL);
        HorizontalLayout teamsHeading = new HorizontalLayout(teamsTitle, hint);
        teamsHeading.setAlignItems(Alignment.BASELINE);
        teamsHeading.setWrap(true);
        add(teamsHeading, createTeamGrid(user, teams));
        if (user != null && (user.isAdmin() || user.isApprovedFor(user.getManagerOf()))) {
            add(createApplications(user), createHistory(user));
        }
    }

    private static void addIfFilled(Div header, HorizontalLayout row) {
        if (row.getComponentCount() > 0) {
            header.add(row);
        }
    }

    private void reload() {
        load(competition.getId());
    }

    private User currentUser() {
        return authenticatedUser.get().orElse(null);
    }

    /** The competition at a glance. */
    private Div createHeader(User user) {
        H2 title = new H2(competition.getName());
        HorizontalLayout heading = new HorizontalLayout(title, Abzeichen.meldung(melderService.istOffen(competition)));
        heading.setAlignItems(Alignment.CENTER);
        heading.setWrap(true);
        if (user != null && user.isAdmin()) {
            Button editButton = new Button(VaadinIcon.EDIT.create(), event ->
                    new EditCompetitionDialog(competition, venueService.list(), changed -> {
                        competitionService.update(changed);
                        reload();
                    }).open());
            editButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            editButton.setAriaLabel("Wettbewerb bearbeiten");
            heading.add(editButton);
        }
        Div facts = new Div();
        facts.addClassName("eckdaten");
        if (competition.getDate() != null) {
            facts.add(createFact(VaadinIcon.CALENDAR, "Datum", new Span(DATE.format(competition.getDate()))));
        }
        if (competition.getRegistrationEnd() != null) {
            facts.add(createFact(VaadinIcon.CLOCK, "Meldefrist",
                    new Span(DATE_TIME.format(competition.getRegistrationEnd()) + " Uhr")));
        }
        Venue venue = competition.getVenue();
        if (venue != null) {
            facts.add(createFact(VaadinIcon.MAP_MARKER, "Ort", new Span(new Text(venue.getDescription() + " "),
                    new Anchor(venue.getMapLink(), "Karte", AnchorTarget.BLANK))));
        }
        Div header = new Div(heading);
        if (competition.getCategory() != null && !competition.getCategory().isBlank()) {
            header.add(new Paragraph(competition.getCategory()));
        }
        header.add(facts);
        header.addClassNames("karte", "wettbewerb");
        return header;
    }

    private static Div createFact(VaadinIcon icon, String label, Span value) {
        Span name = new Span(label);
        name.addClassName("bezeichnung");
        Div fact = new Div(icon.create(), new Div(name, value));
        fact.addClassName("eckdatum");
        return fact;
    }

    private HorizontalLayout createActions(User user, List<Team> teams) {
        HorizontalLayout actions = new HorizontalLayout();
        actions.setAlignItems(Alignment.CENTER);
        actions.setWrap(true);

        Club club = user.getManagerOf();
        if (user.isApprovedFor(club)) {
            Span name = new Span(club.getName());
            name.setClassName(LumoUtility.FontWeight.BOLD);
            Button button = new Button("Mannschaft melden", event -> openRegistration(club));
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            button.setEnabled(melderService.kannMelden(competition, club, user));
            actions.add(new Span("Mein Verein:"), name, button);
        } else if (spielerkontoService.konto(user).isPresent()) {
            if (spielerkontoService.spieler(user).isEmpty()) {
                actions.add(new Span("Ihr Spielerkonto wartet noch auf die Bestätigung durch einen Manager Ihres Vereins."));
            }
        } else if (club != null && !user.isAdmin()) {
            actions.add(new Span("Ihr Zugang für " + club.getName() + " wartet noch auf Freigabe durch den "
                    + "Super-Manager des Vereins oder den Administrator."));
        }

        if (user.isAdmin()) {
            Button button = new Button("(Admin) Mannschaft melden", event -> openAdminRegistration());
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            long handedIn = teams.stream().filter(team -> !team.getPlayers().isEmpty()).count();
            Anchor print = new Anchor("startkarten/" + competition.getId(), "Startkarten drucken", AnchorTarget.BLANK);
            actions.add(button, new Span("Startkarten: " + handedIn + " von " + teams.size()), print);
        }
        return actions;
    }

    /** What a player sees about their own application. */
    private HorizontalLayout createApplication(Player player) {
        HorizontalLayout layout = new HorizontalLayout();
        layout.setAlignItems(Alignment.CENTER);
        layout.setWrap(true);
        boolean possible = bewerbungService.istMoeglich(competition);
        switch (bewerbungService.stand(competition.getId(), player)) {
            case AUFGESTELLT -> layout.add(new Span("Sie sind aufgestellt."
                    + (possible ? " Falls Sie nicht können, geben Sie bitte Ihrem Verein Bescheid." : "")));
            case BEWORBEN -> {
                layout.add(new Span("Sie haben sich um einen Platz beworben."));
                if (possible) {
                    layout.add(new Button("Bewerbung zurückziehen", event -> {
                        Meldungen.versuchen(() -> bewerbungService.zurueckziehen(competition.getId(), currentUser()));
                        reload();
                    }));
                }
            }
            case KEINE -> {
                if (possible) {
                    Button apply = new Button("Ich möchte spielen", event -> {
                        Meldungen.versuchen(() -> bewerbungService.bewerben(competition.getId(), currentUser()));
                        reload();
                    });
                    apply.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                    layout.add(apply);
                }
            }
        }
        return layout;
    }

    private Details createApplications(User user) {
        List<Bewerbung> applications = bewerbungService.bewerbungen(competition.getId(), user);
        Grid<Bewerbung> grid = new Grid<>();
        grid.setAllRowsVisible(true);
        grid.setEmptyStateText("Noch keine Bewerbungen.");
        grid.addColumn(application -> application.player().getName()).setHeader("Spieler").setAutoWidth(true);
        if (user.isAdmin()) {
            grid.addColumn(application -> application.player().getClub().getName()).setHeader("Verein").setAutoWidth(true);
        }
        grid.addColumn(application -> format(application.createdAt())).setHeader("Beworben am").setAutoWidth(true)
                .setFlexGrow(0);
        grid.addComponentColumn(application -> application.linedUp() ? Abzeichen.gut("aufgestellt")
                : Abzeichen.neutral("offen")).setHeader("Stand")
                .setAutoWidth(true).setFlexGrow(0);
        grid.setItems(applications);

        Details details = new Details("Bewerbungen von Spielern (" + applications.size() + ")", grid);
        details.setOpened(!applications.isEmpty());
        details.setWidthFull();
        return details;
    }

    private Set<Player> applicants(User user) {
        return bewerbungService.bewerbungen(competition.getId(), user).stream().map(Bewerbung::player)
                .collect(Collectors.toSet());
    }

    private Grid<Team> createTeamGrid(User user, List<Team> teams) {
        Grid<Team> grid = new Grid<>();
        grid.setAllRowsVisible(true);
        grid.setEmptyStateText("Noch keine Mannschaft gemeldet.");
        grid.addColumn(LitRenderer.of("${index + 1}")).setHeader("#").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Team::getName).setHeader("Name").setAutoWidth(true);

        if (user != null && (user.isAdmin() || user.isApprovedFor(user.getManagerOf()))) {
            grid.addColumn(team -> lineupService.kannSehen(team, user) ? format(team.getRegistered()) : "")
                    .setHeader("Gemeldet").setAutoWidth(true).setFlexGrow(0);
            grid.addComponentColumn(team -> createLineupCell(team, user))
                    .setHeader("Startkarte").setAutoWidth(true).setFlexGrow(0);
            grid.addComponentColumn(team -> {
                if (!melderService.kannMelden(competition, team.getClub(), user)) {
                    return new Span();
                }
                Button button = new Button("Abmelden", event -> confirmWithdrawal(team));
                button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
                return button;
            }).setAutoWidth(true).setFlexGrow(0);
        }
        grid.setPartNameGenerator(team ->
                user != null && user.isApprovedFor(team.getClub()) ? "my-club" : null);
        grid.setItems(teams);
        return grid;
    }

    private Component createLineupCell(Team team, User user) {
        if (!lineupService.kannSehen(team, user)) {
            return new Span();
        }
        int count = team.getPlayers().size();
        if (!lineupService.kannBearbeiten(team, user)) {
            return Abzeichen.startkarte(count);
        }
        String text = count == 0 ? "fehlt" : count + " Spieler";
        Button button = new Button(text, VaadinIcon.EDIT.create(), event -> openLineup(team));
        button.addThemeVariants(ButtonVariant.LUMO_SMALL);
        if (count == 0) {
            button.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        }
        button.setAriaLabel("Startkarte " + team.getName() + ": " + text);
        return button;
    }

    private Details createHistory(User user) {
        Grid<RegistrationEvent> grid = new Grid<>();
        grid.setAllRowsVisible(true);
        grid.setEmptyStateText("Noch keine Einträge.");
        grid.addColumn(event -> format(event.getHappenedAt())).setHeader("Zeit").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(RegistrationEvent::getTeamName).setHeader("Mannschaft").setAutoWidth(true);
        grid.addColumn(event -> switch (event.getType()) {
            case REGISTERED -> "gemeldet";
            case WITHDRAWN -> "abgemeldet";
            case LINEUP_CHANGED -> "Startkarte geändert";
        }).setHeader("Vorgang").setAutoWidth(true);
        grid.addColumn(event -> event.getActorName() == null ? "unbekannt"
                : event.getActorName() + (event.isByAdmin() ? " (durch Admin)" : ""))
                .setHeader("Von").setAutoWidth(true);
        grid.setItems(historyService.verlauf(competition.getId(), user));

        Details details = new Details("Verlauf", grid);
        details.setOpened(true);
        details.setWidthFull();
        return details;
    }

    private void openRegistration(Club club) {
        User user = currentUser();
        Meldungen.versuchen(() -> new LineupDialog("Mannschaft melden: " + club.getName(), "Melden",
                competition.getDate(), playerService.list(club, user), applicants(user), Map.of(), playerIds -> {
            melderService.melden(competition.getId(), club.getId(), playerIds, currentUser());
            reload();
        }).open());
    }

    private void openLineup(Team team) {
        User user = currentUser();
        Meldungen.versuchen(() -> new LineupDialog("Startkarte: " + team.getName(), "Speichern",
                competition.getDate(), playerService.list(team.getClub(), user), applicants(user),
                team.getLineup(), playerIds -> {
            lineupService.speichern(team.getId(), playerIds, currentUser());
            reload();
        }).open());
    }

    private void openAdminRegistration() {
        ClubSelectionDialog dialog = new ClubSelectionDialog(clubService);
        dialog.addConfirmListener(event -> dialog.getSelection().ifPresent(clubs -> {
            Meldungen.versuchen(() -> clubs.forEach(club ->
                    melderService.melden(competition.getId(), club.getId(), Map.of(), currentUser())));
            reload();
        }));
        dialog.open();
    }

    private void confirmWithdrawal(Team team) {
        ConfirmDialog dialog = new ConfirmDialog("Mannschaft abmelden",
                "Wollen Sie die Mannschaft " + team.getName() + " wirklich abmelden?", "Abmelden", event -> {
            Meldungen.versuchen(() -> melderService.abmelden(team.getId(), currentUser()));
            reload();
        });
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.open();
    }

    private static String format(LocalDateTime time) {
        return time == null ? "" : DATE_TIME.format(time);
    }
}
