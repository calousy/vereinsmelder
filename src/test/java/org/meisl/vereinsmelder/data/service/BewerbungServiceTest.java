package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.BewerbungService.Bewerbung;
import org.meisl.vereinsmelder.data.service.BewerbungService.Stand;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.beans.factory.annotation.Autowired;

class BewerbungServiceTest extends DataTest {

    @Autowired
    SpielerkontoService konten;
    @Autowired
    BewerbungService bewerbungen;
    @Autowired
    MelderService melder;
    @Autowired
    LineupService lineups;
    @Autowired
    UserService userService;

    Club club;
    User manager;
    User admin;
    User user;
    Player player;

    @BeforeEach
    void setUp() {
        club = club("SV Mehring");
        manager = user(club, Role.MANAGER);
        admin = user(null, Role.ADMIN);
        user = user(club, Role.USER);
        player = player(club, "20/1");
    }

    void confirm() {
        konten.beantragen(user.getId(), " 20/1 ");
        konten.bestaetigen(user.getId(), player.getId(), manager);
    }

    @Test
    void theClubConfirmsWhoAUserIsAndThatGrantsNothingElse() {
        konten.beantragen(user.getId(), "20/1");
        assertThat(konten.spieler(user)).isEmpty();
        assertThat(konten.konten(club, manager)).singleElement().satisfies(konto -> {
            assertThat(konto.player()).isEqualTo(player);
            assertThat(konto.confirmed()).isFalse();
        });
        for (User actor : new User[] {user, user(club("TSV Polling"), Role.MANAGER), null}) {
            assertThatThrownBy(() -> konten.bestaetigen(user.getId(), player.getId(), actor))
                    .isInstanceOf(MeldungException.class);
            assertThatThrownBy(() -> konten.konten(club, actor)).isInstanceOf(MeldungException.class);
            assertThatThrownBy(() -> konten.entfernen(user.getId(), actor)).isInstanceOf(MeldungException.class);
        }
        konten.bestaetigen(user.getId(), player.getId(), manager);
        assertThat(konten.spieler(user)).contains(player);
        assertThatThrownBy(() -> melder.melden(openCompetition().getId(), club.getId(), lineup(player), user))
                .isInstanceOf(MeldungException.class);
    }

    @Test
    void aChangedPassNumberOrClubNeedsANewConfirmation() {
        confirm();
        konten.beantragen(user.getId(), "20/1");
        userService.toggleRole(user, Role.MAN);
        assertThat(konten.spieler(user)).contains(player);

        konten.beantragen(user.getId(), "20/2");
        assertThat(konten.spieler(user)).isEmpty();
        assertThatThrownBy(() -> konten.bestaetigen(user.getId(), player.getId(), manager))
                .isInstanceOf(MeldungException.class);

        konten.beantragen(user.getId(), "20/1");
        konten.bestaetigen(user.getId(), player.getId(), manager);
        User moved = users.findById(user.getId()).orElseThrow();
        moved.setManagerOf(club("TSV Polling"));
        assertThat(konten.spieler(users.save(moved))).isEmpty();
    }

    @Test
    void aPlayerHasOneConfirmedAccountAndItCanBeTakenBack() {
        confirm();
        User twin = user(club, Role.USER);
        konten.beantragen(twin.getId(), "20/1");
        assertThatThrownBy(() -> konten.bestaetigen(twin.getId(), player.getId(), manager))
                .isInstanceOf(MeldungException.class).hasMessageContaining("schon");
        konten.entfernen(user.getId(), manager);
        assertThat(konten.spieler(user)).isEmpty();
        konten.bestaetigen(twin.getId(), player.getId(), manager);
        konten.beantragen(twin.getId(), "");
        assertThat(konten.konto(twin)).isEmpty();
        userService.delete(user.getId());
    }

    @Test
    void appliesAndWithdrawsUntilLinedUp() {
        Competition competition = openCompetition();
        assertThatThrownBy(() -> bewerbungen.bewerben(competition.getId(), user)).isInstanceOf(MeldungException.class);
        confirm();
        bewerbungen.bewerben(competition.getId(), user);
        bewerbungen.bewerben(competition.getId(), user);
        assertThat(bewerbungen.stand(competition.getId(), player)).isEqualTo(Stand.BEWORBEN);
        assertThat(bewerbungen.bewerbungen(competition.getId(), manager)).singleElement()
                .matches(b -> !b.linedUp());
        bewerbungen.zurueckziehen(competition.getId(), user);
        assertThat(bewerbungen.stand(competition.getId(), player)).isEqualTo(Stand.KEINE);

        bewerbungen.bewerben(competition.getId(), user);
        Team team = melder.melden(competition.getId(), club.getId(), lineup(player), manager);
        assertThat(bewerbungen.stand(competition.getId(), player)).isEqualTo(Stand.AUFGESTELLT);
        assertThat(bewerbungen.bewerbungen(competition.getId(), manager)).singleElement().matches(Bewerbung::linedUp);
        assertThatThrownBy(() -> bewerbungen.zurueckziehen(competition.getId(), user))
                .isInstanceOf(MeldungException.class).hasMessageContaining("aufgestellt");
        lineups.speichern(team.getId(), lineup(), manager);
        bewerbungen.zurueckziehen(competition.getId(), user);
    }

    @Test
    void onlyTheOwnClubAndTheAdminSeeApplications() {
        confirm();
        Competition competition = openCompetition();
        bewerbungen.bewerben(competition.getId(), user);
        assertThat(bewerbungen.bewerbungen(competition.getId(), admin)).hasSize(1);
        assertThat(bewerbungen.bewerbungen(competition.getId(), user(club("TSV Polling"), Role.MANAGER))).isEmpty();
        assertThat(bewerbungen.bewerbungen(competition.getId(), user)).isEmpty();
        assertThat(bewerbungen.bewerbungen(competition.getId(), null)).isEmpty();
    }

    @Test
    void applyingIsPossibleThroughTheCompetitionDay() {
        confirm();
        LocalDate today = LocalDate.now(BERLIN);
        bewerbungen.bewerben(competition(today, null).getId(), user);
        Competition over = competition(today.minusDays(1), null);
        assertThatThrownBy(() -> bewerbungen.bewerben(over.getId(), user)).isInstanceOf(MeldungException.class);
    }
}
