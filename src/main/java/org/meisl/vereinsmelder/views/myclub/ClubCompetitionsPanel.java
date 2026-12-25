package org.meisl.vereinsmelder.views.myclub;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLink;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.service.LineupService.ClubTeams;
import org.meisl.vereinsmelder.views.competition.CompetitionView;

/** The competitions a club is or was registered for, one row per team. */
class ClubCompetitionsPanel extends VerticalLayout {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    ClubCompetitionsPanel(ClubTeams teams) {
        setPadding(false);
        add(new H3("Anstehend"), createGrid(teams.upcoming(), "Für keinen anstehenden Wettbewerb gemeldet."),
                new H3("Vergangen"), createGrid(teams.past(), "Noch keine vergangenen Wettbewerbe."));
    }

    private static Grid<Team> createGrid(List<Team> teams, String emptyText) {
        Grid<Team> grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setAllRowsVisible(true);
        grid.setEmptyStateText(emptyText);
        grid.addColumn(team -> {
            LocalDate date = team.getCompetition().getDate();
            return date == null ? "offen" : DATE.format(date);
        }).setHeader("Datum").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(team -> {
            Competition competition = team.getCompetition();
            return new RouterLink(competition.getName(), CompetitionView.class, competition.getId().toString());
        }).setHeader("Wettbewerb").setAutoWidth(true);
        grid.addColumn(Team::getName).setHeader("Mannschaft").setAutoWidth(true);
        grid.addColumn(team -> team.getPlayers().isEmpty() ? "fehlt" : team.getPlayers().size() + " Spieler")
                .setHeader("Startkarte").setAutoWidth(true).setFlexGrow(0);
        grid.setItems(teams);
        return grid;
    }
}
