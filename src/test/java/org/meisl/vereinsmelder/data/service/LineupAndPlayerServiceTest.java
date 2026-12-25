package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.beans.factory.annotation.Autowired;

class LineupAndPlayerServiceTest extends DataTest {

    @Autowired
    MelderService melder;
    @Autowired
    LineupService lineups;
    @Autowired
    PlayerService playerService;
    @Autowired
    HistoryService history;

    Club club;
    User manager;
    User admin;

    @BeforeEach
    void setUp() {
        club = club("SV Mehring");
        manager = user(club, Role.MANAGER);
        admin = user(null, Role.ADMIN);
    }

    Map<Integer, Player> rows(Competition competition) {
        return lineups.teams(competition.getId()).getFirst().getLineup();
    }

    Collection<Player> card(Competition competition) {
        return lineups.teams(competition.getId()).getFirst().getPlayers();
    }

    @Test
    void cardCanBeHandedInWithTheRegistrationAndChangedLater() {
        Competition competition = openCompetition();
        Player a = player(club, "20/1");
        Player b = player(club, "20/2");
        Team team = melder.melden(competition.getId(), club.getId(), lineup(a), manager);
        assertThat(card(competition)).containsExactly(a);

        lineups.speichern(team.getId(), lineup(a, b), manager);
        assertThat(card(competition)).containsExactlyInAnyOrder(a, b);
        lineups.speichern(team.getId(), lineup(a, b), manager);
        assertThat(history.verlauf(competition.getId(), manager)).hasSize(2);
    }

    @Test
    void playersKeepTheirRowsAndCanSwapThem() {
        Competition competition = openCompetition();
        Player a = player(club, "20/1");
        Player b = player(club, "20/2");
        Team team = melder.melden(competition.getId(), club.getId(), Map.of(1, a.getId(), 4, b.getId()), manager);
        assertThat(rows(competition)).isEqualTo(Map.of(1, a, 4, b));
        lineups.speichern(team.getId(), Map.of(1, b.getId(), 4, a.getId()), manager);
        assertThat(rows(competition)).isEqualTo(Map.of(1, b, 4, a));
        assertThat(history.verlauf(competition.getId(), manager)).hasSize(2);
        lineups.speichern(team.getId(), Map.of(6, a.getId()), manager);
        assertThat(rows(competition)).isEqualTo(Map.of(6, a));
    }

    @Test
    void aCardHasSixRowsEvenForTheAdminAndNobodyTwice() {
        Competition competition = openCompetition();
        Player[] six = new Player[6];
        for (int i = 0; i < 6; i++) {
            six[i] = player(club, "20/" + i);
        }
        Map<Integer, UUID> seven = lineup(six);
        seven.put(7, player(club, "20/7").getId());

        Team team = melder.melden(competition.getId(), club.getId(), lineup(six), manager);
        assertThatThrownBy(() -> lineups.speichern(team.getId(), seven, admin))
                .isInstanceOf(MeldungException.class).hasMessageContaining("höchstens 6 Spieler");
        assertThatThrownBy(() -> lineups.speichern(team.getId(), lineup(six[0], six[0]), manager))
                .isInstanceOf(MeldungException.class).hasMessageContaining("mehrfach");
        assertThatThrownBy(() -> melder.melden(competition.getId(), club.getId(), seven, manager))
                .isInstanceOf(MeldungException.class);
        assertThat(lineups.teams(competition.getId())).hasSize(1);
        assertThat(card(competition)).hasSize(6);
    }

    @Test
    void playersOfOtherClubsAreRefusedAndNothingIsRegistered() {
        Competition competition = openCompetition();
        Player foreign = player(club("TSV Polling"), "20/3");
        assertThatThrownBy(() -> melder.melden(competition.getId(), club.getId(), lineup(foreign), manager))
                .isInstanceOf(MeldungException.class);
        assertThat(lineups.teams(competition.getId())).isEmpty();
        assertThat(history.verlauf(competition.getId(), admin)).isEmpty();
    }

    @Test
    void removedPlayersStayOnExistingCardsButCannotBeAdded() {
        Competition competition = openCompetition();
        Player a = player(club, "20/1");
        Player b = player(club, "20/2");
        Team team = melder.melden(competition.getId(), club.getId(), lineup(a), manager);
        playerService.remove(a.getId(), manager);
        lineups.speichern(team.getId(), lineup(a, b), manager);
        assertThat(card(competition)).containsExactlyInAnyOrder(a, b);

        Team second = melder.melden(competition.getId(), club.getId(), lineup(), manager);
        assertThatThrownBy(() -> lineups.speichern(second.getId(), lineup(a), manager))
                .isInstanceOf(MeldungException.class);
    }

    @Test
    void cardIsEditableThroughTheCompetitionDayAndByTheAdminAfterwards() {
        LocalDate today = LocalDate.now(BERLIN);
        Map<Integer, UUID> ids = lineup(player(club, "20/1"));
        Team onTheDay = melder.melden(competition(today, null).getId(), club.getId(), lineup(), admin);
        Team over = melder.melden(competition(today.minusDays(1), null).getId(), club.getId(), lineup(), admin);
        lineups.speichern(onTheDay.getId(), ids, manager);
        assertThatThrownBy(() -> lineups.speichern(over.getId(), ids, manager)).isInstanceOf(MeldungException.class);
        lineups.speichern(over.getId(), ids, admin);
    }

    @Test
    void aClubSeesItsUpcomingAndPastCompetitions() {
        LocalDate today = LocalDate.now(BERLIN);
        for (Integer days : new Integer[] {-1, 9, -30, 0, null}) {
            Competition competition = competition(days == null ? null : today.plusDays(days), null);
            melder.melden(competition.getId(), club.getId(), lineup(), admin);
        }
        Team withdrawn = melder.melden(openCompetition().getId(), club.getId(), lineup(), admin);
        melder.abmelden(withdrawn.getId(), admin);
        melder.melden(openCompetition().getId(), club("TSV Polling").getId(), lineup(), admin);

        LineupService.ClubTeams teams = lineups.vereinsTeams(club, manager);
        assertThat(teams.upcoming()).extracting(team -> team.getCompetition().getDate())
                .containsExactly(today, today.plusDays(9), null);
        assertThat(teams.past()).extracting(team -> team.getCompetition().getDate())
                .containsExactly(today.minusDays(1), today.minusDays(30));
        assertThatThrownBy(() -> lineups.vereinsTeams(club, user(club, Role.USER)))
                .isInstanceOf(MeldungException.class);
    }

    @Test
    void playersAreVisibleToTheOwnClubAndAdminOnly() {
        player(club, "20/1");
        assertThat(playerService.list(club, manager)).hasSize(1);
        assertThat(playerService.list(club, admin)).hasSize(1);
        assertThatThrownBy(() -> playerService.list(club, user(club, Role.USER))).isInstanceOf(MeldungException.class);
        assertThatThrownBy(() -> playerService.list(club, user(club("TSV Polling"), Role.MANAGER)))
                .isInstanceOf(MeldungException.class);
    }

    @Test
    void passNumberIsUniqueAndPassListPlayersAreReadOnly() {
        Player listed = player(club, "20/1");
        listed.setFromPassList(true);
        players.save(listed);
        Player twin = new Player();
        twin.setClub(club);
        twin.setFirstname("Resi");
        twin.setLastname("Maier");
        twin.setPassNumber(" 20/1 ");
        assertThatThrownBy(() -> playerService.save(twin, manager)).hasMessageContaining("20/1");
        assertThatThrownBy(() -> playerService.remove(listed.getId(), manager)).hasMessageContaining("Passliste");
        twin.setPassNumber(" ");
        assertThatThrownBy(() -> playerService.save(twin, manager)).hasMessageContaining("Passnummer fehlt");
    }
}
