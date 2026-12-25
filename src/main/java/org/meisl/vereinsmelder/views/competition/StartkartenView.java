package org.meisl.vereinsmelder.views.competition;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Table;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.service.CompetitionService;
import org.meisl.vereinsmelder.data.service.LineupService;

/** All line-up cards of a competition, one per printed page. */
@PageTitle("Startkarten")
@Route("startkarten")
@RolesAllowed("ADMIN")
public class StartkartenView extends Div implements HasUrlParameter<String> {

    private final CompetitionService competitionService;
    private final LineupService lineupService;

    public StartkartenView(CompetitionService competitionService, LineupService lineupService) {
        this.competitionService = competitionService;
        this.lineupService = lineupService;
        addClassName("startkarten");
    }

    @Override
    public void setParameter(BeforeEvent event, String uuid) {
        removeAll();
        Competition competition = competitionService.get(UUID.fromString(uuid)).orElseThrow();
        List<Team> teams = lineupService.teams(competition.getId());
        String missing = teams.stream().filter(team -> team.getPlayers().isEmpty()).map(Team::getName)
                .collect(Collectors.joining(", "));

        Button print = new Button("Drucken", VaadinIcon.PRINT.create(),
                click -> UI.getCurrent().getPage().executeJs("window.print()"));
        print.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Div toolbar = new Div(print, new Paragraph(teams.isEmpty() ? "Es ist keine Mannschaft gemeldet."
                : missing.isEmpty() ? "Alle Startkarten sind da." : "Startkarte fehlt: " + missing));
        toolbar.addClassName("startkarten-toolbar");
        add(toolbar);

        teams.stream().filter(team -> !team.getPlayers().isEmpty()).forEach(team -> add(createCard(competition, team)));
    }

    private static Section createCard(Competition competition, Team team) {
        String details = Stream.of(competition.getName(), competition.getCategory(),
                        competition.getDate() == null ? null
                                : DateTimeFormatter.ofPattern("dd.MM.yyyy").format(competition.getDate()))
                .filter(text -> text != null && !text.isBlank()).collect(Collectors.joining(" · "));

        Table table = new Table();
        table.addHeaderRow("Nr.", "Vorname", "Name", "Passnummer");
        List<Player> players = team.getPlayers().stream()
                .sorted(Comparator.comparing(Player::getLastname).thenComparing(Player::getFirstname)).toList();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            table.addRow(String.valueOf(i + 1), player.getFirstname(), player.getLastname(), player.getPassNumber());
        }

        Section card = new Section(new H2("Startkarte: " + team.getName()), new Paragraph(details), table);
        card.addClassName("startkarte");
        return card;
    }
}
