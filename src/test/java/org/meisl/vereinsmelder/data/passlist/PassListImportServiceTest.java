package org.meisl.vereinsmelder.data.passlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class PassListImportServiceTest extends DataTest {

    static final LocalDate VALID_UNTIL = LocalDate.of(2033, 10, 6);

    @MockitoBean
    PassListSource source;
    @Autowired
    PassListImportService service;

    User admin;
    Club club;

    @BeforeEach
    void setUp() {
        admin = user(null, Role.ADMIN);
        club = club("DJK SG Test");
    }

    PassListEntry entry(String pass, String clubName) {
        return new PassListEntry("Sepp", "Maier", pass, clubName, VALID_UNTIL);
    }

    List<Player> active(Club club) {
        return players.findByClubAndActiveTrueOrderByLastnameAscFirstnameAsc(club);
    }

    @Test
    void matchesClubsByNameIgnoringPunctuationOrByPassListName() {
        Club other = club("VfR Walkersaich");
        other.setPassListName("RfV Irgendwo");
        clubs.save(other);
        when(source.load()).thenReturn(List.of(
                entry("20/1", club.getName().replace("DJK SG", "djk-sg")),
                entry("20/2", "RfV  Irgendwo"),
                entry("20/3", "TSV Unbekannt"),
                entry("", club.getName())));

        var result = service.importieren(admin);

        assertThat(active(club)).extracting(Player::getPassNumber).containsExactly("20/1");
        assertThat(active(other)).extracting(Player::getPassNumber).containsExactly("20/2");
        assertThat(result.imported()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.unknownClubs()).containsExactly(java.util.Map.entry("TSV Unbekannt", 1));
    }

    @Test
    void hidesPlayersMissingFromTheListButKeepsManualOnes() {
        player(club, "20/9");
        when(source.load()).thenReturn(List.of(entry("20/1", club.getName()), entry("20/2", club.getName())));
        service.importieren(admin);
        when(source.load()).thenReturn(List.of(entry("20/2", club.getName())));
        assertThat(service.importieren(admin).hidden()).isEqualTo(1);
        assertThat(active(club)).extracting(Player::getPassNumber).containsExactlyInAnyOrder("20/9", "20/2");
    }

    @Test
    void adoptsManualPlayersAndMovesPlayersBetweenClubs() {
        Player manual = player(club, "20/1");
        when(source.load()).thenReturn(List.of(entry("20/1", club.getName())));
        service.importieren(admin);
        assertThat(active(club)).containsExactly(manual);
        assertThat(manual.isFromPassList()).isTrue();
        assertThat(manual.getPassValidUntil()).isEqualTo(VALID_UNTIL);

        Club other = club("TSV Polling");
        when(source.load()).thenReturn(List.of(entry("20/1", other.getName())));
        service.importieren(admin);
        assertThat(active(club)).isEmpty();
        assertThat(active(other)).containsExactly(manual);
    }

    @Test
    void emptyListAndNonAdminsChangeNothing() {
        when(source.load()).thenReturn(List.of(entry("20/1", club.getName())));
        assertThatThrownBy(() -> service.importieren(user(club, Role.SUPERMANAGER)))
                .isInstanceOf(MeldungException.class);
        service.importieren(admin);
        when(source.load()).thenReturn(List.of());
        assertThatThrownBy(() -> service.importieren(admin)).isInstanceOf(PassListException.class);
        assertThat(active(club)).hasSize(1);
    }
}
