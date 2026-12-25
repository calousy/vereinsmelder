package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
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

    Set<Player> card(Competition competition) {
        return lineups.teams(competition.getId()).getFirst().getPlayers();
    }

    @Test
    void cardCanBeHandedInWithTheRegistrationAndChangedLater() {
        Competition competition = openCompetition();
        Player a = player(club, "20/1");
        Player b = player(club, "20/2");
        Team team = melder.melden(competition.getId(), club.getId(), Set.of(a.getId()), manager);
        assertThat(card(competition)).containsExactly(a);

        lineups.speichern(team.getId(), Set.of(a.getId(), b.getId()), manager);
        assertThat(card(competition)).containsExactlyInAnyOrder(a, b);
        lineups.speichern(team.getId(), Set.of(a.getId(), b.getId()), manager);
        assertThat(history.verlauf(competition.getId(), manager)).hasSize(2);
    }

    @Test
    void aCardHoldsAtMostFivePlayersEvenForTheAdmin() {
        Competition competition = openCompetition();
        Set<UUID> five = new HashSet<>();
        for (int i = 1; i <= 5; i++) {
            five.add(player(club, "20/" + i).getId());
        }
        Set<UUID> six = new HashSet<>(five);
        six.add(player(club, "20/6").getId());

        Team team = melder.melden(competition.getId(), club.getId(), five, manager);
        assertThat(card(competition)).hasSize(5);
        assertThatThrownBy(() -> lineups.speichern(team.getId(), six, admin))
                .isInstanceOf(MeldungException.class).hasMessageContaining("höchstens 5 Spieler");
        assertThatThrownBy(() -> melder.melden(competition.getId(), club.getId(), six, manager))
                .isInstanceOf(MeldungException.class);
        assertThat(lineups.teams(competition.getId())).hasSize(1);
        assertThat(card(competition)).hasSize(5);
    }

    @Test
    void playersOfOtherClubsAreRefusedAndNothingIsRegistered() {
        Competition competition = openCompetition();
        Player foreign = player(club("TSV Polling"), "20/3");
        assertThatThrownBy(() -> melder.melden(competition.getId(), club.getId(), Set.of(foreign.getId()), manager))
                .isInstanceOf(MeldungException.class);
        assertThat(lineups.teams(competition.getId())).isEmpty();
        assertThat(history.verlauf(competition.getId(), admin)).isEmpty();
    }

    @Test
    void removedPlayersStayOnExistingCardsButCannotBeAdded() {
        Competition competition = openCompetition();
        Player a = player(club, "20/1");
        Player b = player(club, "20/2");
        Team team = melder.melden(competition.getId(), club.getId(), Set.of(a.getId()), manager);
        playerService.remove(a.getId(), manager);
        lineups.speichern(team.getId(), Set.of(a.getId(), b.getId()), manager);
        assertThat(card(competition)).containsExactlyInAnyOrder(a, b);

        Team second = melder.melden(competition.getId(), club.getId(), Set.of(), manager);
        assertThatThrownBy(() -> lineups.speichern(second.getId(), Set.of(a.getId()), manager))
                .isInstanceOf(MeldungException.class);
    }

    @Test
    void cardIsEditableThroughTheCompetitionDayAndByTheAdminAfterwards() {
        LocalDate today = LocalDate.now(BERLIN);
        Set<UUID> ids = Set.of(player(club, "20/1").getId());
        Team onTheDay = melder.melden(competition(today, null).getId(), club.getId(), Set.of(), admin);
        Team over = melder.melden(competition(today.minusDays(1), null).getId(), club.getId(), Set.of(), admin);
        lineups.speichern(onTheDay.getId(), ids, manager);
        assertThatThrownBy(() -> lineups.speichern(over.getId(), ids, manager)).isInstanceOf(MeldungException.class);
        lineups.speichern(over.getId(), ids, admin);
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
