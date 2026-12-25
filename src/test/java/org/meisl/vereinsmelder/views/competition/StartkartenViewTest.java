package org.meisl.vereinsmelder.views.competition;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Table;
import com.vaadin.flow.component.html.TableRow;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.meisl.vereinsmelder.data.service.CompetitionService;
import org.meisl.vereinsmelder.data.service.LineupService;
import org.meisl.vereinsmelder.data.service.MelderService;
import org.meisl.vereinsmelder.data.service.VenueService;
import org.springframework.beans.factory.annotation.Autowired;

class StartkartenViewTest extends DataTest {

    @Autowired
    CompetitionService competitionService;
    @Autowired
    LineupService lineups;
    @Autowired
    MelderService melder;
    @Autowired
    VenueService venues;

    Competition competition;

    void team(int playerCount) {
        Club club = club("SV Mehring");
        Player[] lineup = new Player[playerCount];
        for (int i = 1; i <= playerCount; i++) {
            Player player = player(club, "20/" + i);
            player.setLastname("Maier" + i);
            player.setPassValidUntil(i == 2 ? null : LocalDate.of(2033, 10, i));
            lineup[i - 1] = players.save(player);
        }
        User admin = user(null, Role.ADMIN);
        melder.melden(competition.getId(), club.getId(), lineup(lineup), admin);
    }

    StartkartenView view() {
        StartkartenView view = new StartkartenView(competitionService, lineups);
        view.setParameter(null, competition.getId().toString());
        return view;
    }

    static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(StartkartenViewTest::all));
    }

    static List<Component> byClass(Component root, String name) {
        return all(root).filter(c -> c.getElement().getClassList().contains(name)).toList();
    }

    @Test
    void everyCardHasSixRowsAndEmptyOnesFollowThePlayers() {
        for (int playerCount : new int[] {6, 2}) {
            competition = openCompetition();
            team(playerCount);
            List<Table> tables = all(view()).filter(Table.class::isInstance).map(Table.class::cast).toList();
            assertThat(tables).hasSize(1);
            List<TableRow> rows = tables.getFirst().getBodyRows();
            assertThat(rows).hasSize(6);
            for (int row = 0; row < 6; row++) {
                String text = rows.get(row).getElement().getTextRecursively();
                assertThat(text).startsWith(String.valueOf(row + 1));
                if (row < playerCount) {
                    assertThat(text).contains("Maier" + (row + 1), "Sepp", "20/" + (row + 1));
                    if (row != 1) {
                        assertThat(text).contains("0" + (row + 1) + ".10.2033");
                    }
                } else {
                    assertThat(text).doesNotContain("Maier", "Sepp", "20/");
                }
            }
        }
    }

    @Test
    void rowsStayWhereTheClubPutThem() {
        competition = openCompetition();
        Club club = club("SV Mehring");
        melder.melden(competition.getId(), club.getId(), Map.of(3, player(club, "20/1").getId()),
                user(null, Role.ADMIN));
        Table table = all(view()).filter(Table.class::isInstance).map(Table.class::cast).findFirst().orElseThrow();
        assertThat(table.getBodyRows()).extracting(row -> row.getElement().getTextRecursively()).containsExactly(
                "1Mannschaftsführer(in) = C", "2Ersatz-Ma.-führer (in)", "3Spieler (in)MaierSepp20/1",
                "4Spieler (in)", "5Spieler (in)", "6Spieler (in)");
    }

    @Test
    void namesPlayersWhosePassIsExpiredOnTheDay() {
        competition = openCompetition();
        team(2);
        assertThat(view().getElement().getTextRecursively()).doesNotContain("abgelaufen");
        competition.setDate(LocalDate.of(2033, 10, 2));
        competitions.save(competition);
        assertThat(view().getElement().getTextRecursively())
                .contains("Pass am Wettbewerbstag abgelaufen: ", "Maier1, Sepp (01.10.2033)")
                .doesNotContain("Maier2, Sepp (");
    }

    @Test
    void printsOnlyTheTownOfTheVenue() {
        Venue venue = new Venue();
        venue.setName("Stockhalle");
        venue.setStreet("Hauptstr.");
        venue.setZip("84561");
        competition = openCompetition();
        competition.setVenue(venues.save(venue));
        competitions.save(competition);
        team(1);
        assertThat(byClass(view(), "startkarte-kopf").getFirst().getElement().getTextRecursively()).endsWith("Ort:");

        venue.setToponym("Mehring");
        venues.save(venue);
        assertThat(byClass(view(), "startkarte-kopf").getFirst().getElement().getTextRecursively())
                .endsWith("Ort:Mehring");
    }

    @Test
    void threeCardsShareAPageAndEachPageIsFollowedByItsBack() {
        competition = openCompetition();
        for (int i = 0; i < 4; i++) {
            team(1);
        }
        List<Component> pages = byClass(view(), "startkarten-seite");
        assertThat(pages).extracting(p -> p.getChildren().count()).containsExactly(3L, 3L, 1L, 1L);
        assertThat(pages).extracting(p -> p.getElement().getClassList().contains("rueckseite"))
                .containsExactly(false, true, false, true);
    }
}
