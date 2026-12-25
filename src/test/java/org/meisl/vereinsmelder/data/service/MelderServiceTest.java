package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.RegistrationEvent;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.beans.factory.annotation.Autowired;

class MelderServiceTest extends DataTest {

    @Autowired
    MelderService melder;
    @Autowired
    LineupService lineups;
    @Autowired
    HistoryService history;

    Club club;
    User manager;
    User admin;
    Competition open;

    @BeforeEach
    void setUp() {
        club = club("SV Mehring");
        manager = user(club, Role.USER, Role.MANAGER);
        admin = user(null, Role.ADMIN);
        open = openCompetition();
    }

    Team melden(Competition competition, User actor) {
        return melder.melden(competition.getId(), club.getId(), Set.of(), actor);
    }

    List<String> teamNames() {
        return lineups.teams(open.getId()).stream().map(Team::getName).toList();
    }

    @Test
    void historyTellsWhoDidWhatNewestFirst() {
        Team team = melden(open, manager);
        melder.abmelden(team.getId(), admin);

        List<RegistrationEvent> events = history.verlauf(open.getId(), manager);
        assertThat(events).extracting(RegistrationEvent::getType)
                .containsExactly(RegistrationEvent.Type.WITHDRAWN, RegistrationEvent.Type.REGISTERED);
        assertThat(events).extracting(RegistrationEvent::isByAdmin).containsExactly(true, false);
        assertThat(events).allSatisfy(e -> {
            assertThat(e.getActorName()).isEqualTo("Hans Huber");
            assertThat(e.getTeamName()).isEqualTo(club.getName());
            assertThat(e.getHappenedAt()).isNotNull();
        });
    }

    @Test
    void withdrawsExactlyTheChosenTeamAndReusesItsName() {
        Team first = melden(open, manager);
        melden(open, manager);
        melder.abmelden(first.getId(), manager);
        assertThat(teamNames()).containsExactly(club.getName() + " 2");

        melden(open, manager);
        assertThat(teamNames()).containsExactlyInAnyOrder(club.getName(), club.getName() + " 2");
    }

    @Test
    void withdrawingTwiceIsRefusedAndNotRecordedAgain() {
        Team team = melden(open, manager);
        melder.abmelden(team.getId(), manager);
        assertThatThrownBy(() -> melder.abmelden(team.getId(), manager))
                .isInstanceOf(MeldungException.class).hasMessageContaining("bereits abgemeldet");
        assertThat(history.verlauf(open.getId(), manager)).hasSize(2);
    }

    @Test
    void afterTheDeadlineOnlyTheAdminMayAct() {
        Competition closed = closedCompetition();
        assertThatThrownBy(() -> melden(closed, manager))
                .isInstanceOf(MeldungException.class).hasMessageContaining("Meldefrist");
        Team team = melden(closed, admin);
        assertThatThrownBy(() -> melder.abmelden(team.getId(), manager)).isInstanceOf(MeldungException.class);
        melder.abmelden(team.getId(), admin);
    }

    @Test
    void withoutDeadlineRegistrationIsOpenThroughTheCompetitionDay() {
        LocalDate today = LocalDate.now(BERLIN);
        assertThat(melder.istOffen(competition(today, null))).isTrue();
        assertThat(melder.istOffen(competition(today.minusDays(1), null))).isFalse();
        assertThat(melder.istOffen(competition(null, null))).isTrue();
    }

    @Test
    void strangersAndUnapprovedUsersMayNotRegister() {
        User unapproved = user(club, Role.USER);
        User stranger = user(club("TSV Polling"), Role.MANAGER);
        for (User actor : new User[] {unapproved, stranger, null}) {
            assertThatThrownBy(() -> melden(open, actor)).isInstanceOf(MeldungException.class);
        }
        Team team = melden(open, manager);
        assertThatThrownBy(() -> melder.abmelden(team.getId(), stranger)).isInstanceOf(MeldungException.class);
    }

    @Test
    void historyIsVisibleToTheOwnClubAndAdminOnly() {
        melden(open, manager);
        assertThat(history.verlauf(open.getId(), admin)).hasSize(1);
        assertThat(history.verlauf(open.getId(), user(club("TSV Polling"), Role.MANAGER))).isEmpty();
        assertThat(history.verlauf(open.getId(), user(club, Role.USER))).isEmpty();
        assertThat(history.verlauf(open.getId(), null)).isEmpty();
    }
}
