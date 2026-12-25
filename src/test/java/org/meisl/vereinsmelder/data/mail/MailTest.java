package org.meisl.vereinsmelder.data.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.PasswordReset;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.meisl.vereinsmelder.data.service.LineupService;
import org.meisl.vereinsmelder.data.service.MelderService;
import org.meisl.vereinsmelder.data.service.PasswordResetRepository;
import org.meisl.vereinsmelder.data.service.PasswordResetService;
import org.meisl.vereinsmelder.data.service.UserService;
import org.meisl.vereinsmelder.data.service.VenueService;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@TestPropertySource(properties = {"spring.mail.host=mail.test", "app.mail.from=app@example.org",
        "app.base-url=https://melden.example.org/"})
class MailTest extends DataTest {

    @MockitoBean
    JavaMailSender sender;
    @Autowired
    MelderService melder;
    @Autowired
    LineupService lineups;
    @Autowired
    PasswordResetService resetService;
    @Autowired
    PasswordResetRepository resets;
    @Autowired
    UserService userService;
    @Autowired
    PasswordEncoder encoder;
    @Autowired
    VenueService venues;

    Club club;
    User manager;

    @BeforeEach
    void setUp() {
        club = club("SV Mehring");
        manager = withEmail(user(club, Role.MANAGER));
    }

    User withEmail(User user) {
        user.setEmail(UUID.randomUUID() + "@example.org");
        return users.save(user);
    }

    List<SimpleMailMessage> sent(int count) {
        ArgumentCaptor<SimpleMailMessage> mails = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, timeout(3000).times(count)).send(mails.capture());
        return mails.getAllValues();
    }

    void nothingSent() {
        verify(sender, after(300).never()).send(any(SimpleMailMessage.class));
    }

    String requestToken() {
        resetService.anfordern(manager.getUsername());
        String text = sent(1).getFirst().getText();
        return text.replaceAll("(?s).*https://melden.example.org/neues-passwort/(\\S+).*", "$1");
    }

    boolean passwordIs(String password) {
        return encoder.matches(password, users.findById(manager.getId()).orElseThrow().getHashedPassword());
    }

    @Test
    void confirmsToAllApprovedManagersWithoutPlayerNames() {
        User superManager = withEmail(user(club, Role.SUPERMANAGER));
        withEmail(user(club, Role.USER));
        withEmail(user(club("TSV Polling"), Role.MANAGER));
        user(club, Role.MANAGER);
        Player player = player(club, "20/1");
        Competition competition = openCompetition();

        melder.melden(competition.getId(), club.getId(), lineup(player), user(null, Role.ADMIN));

        List<SimpleMailMessage> mails = sent(2);
        assertThat(mails).extracting(m -> m.getTo()[0])
                .containsExactlyInAnyOrder(manager.getEmail(), superManager.getEmail());
        assertThat(mails).allSatisfy(m -> {
            assertThat(m.getTo()).hasSize(1);
            assertThat(m.getSubject()).isEqualTo(club.getName() + " gemeldet: Kreispokal");
            assertThat(m.getText()).contains("Hans Huber (durch Admin)", "Meldefrist: ",
                    "https://melden.example.org/wettbewerb/" + competition.getId()).doesNotContain("Maier", "20/1");
        });
    }

    @Test
    void namesTheVenueIfThereIsOne() {
        Venue venue = new Venue();
        venue.setName("Stockhalle");
        venue.setToponym("Mehring");
        Competition competition = openCompetition();
        melder.melden(competition.getId(), club.getId(), lineup(), manager);
        assertThat(sent(1).getFirst().getText()).doesNotContain("Ort:");
        competition.setVenue(venues.save(venue));
        competitions.save(competition);
        melder.melden(competition.getId(), club.getId(), lineup(), manager);
        assertThat(sent(2).getLast().getText()).contains("\nOrt: Stockhalle, Mehring\n");
    }

    @Test
    void confirmsWithdrawalsButNotLineupsOrRefusals() {
        Team team = melder.melden(openCompetition().getId(), club.getId(), lineup(), manager);
        lineups.speichern(team.getId(), lineup(player(club, "20/1")), manager);
        melder.abmelden(team.getId(), manager);
        assertThatThrownBy(() -> melder.abmelden(team.getId(), manager)).isInstanceOf(MeldungException.class);
        assertThat(sent(2)).extracting(SimpleMailMessage::getSubject).containsExactlyInAnyOrder(
                club.getName() + " gemeldet: Kreispokal", club.getName() + " abgemeldet: Kreispokal");
    }

    @Test
    void refusedRegistrationSendsNothing() {
        Player foreign = player(club("TSV Polling"), "20/1");
        UUID competition = openCompetition().getId();
        assertThatThrownBy(() -> melder.melden(competition, club.getId(), lineup(foreign), manager))
                .isInstanceOf(MeldungException.class);
        nothingSent();
    }

    @Test
    void aBrokenMailServerDoesNotStopTheRegistration() {
        doThrow(new MailSendException("down")).when(sender).send(any(SimpleMailMessage.class));
        Competition competition = openCompetition();
        melder.melden(competition.getId(), club.getId(), lineup(), manager);
        sent(1);
        assertThat(lineups.teams(competition.getId())).hasSize(1);
    }

    @Test
    void resetLinkWorksOnceAndIsNotStoredInPlainText() {
        String token = requestToken();
        assertThat(resets.findById(manager.getId()).orElseThrow().getTokenHash()).isNotEqualTo(token);
        assertThat(resetService.istGueltig(token)).isTrue();
        assertThatThrownBy(() -> resetService.einloesen(token, "")).isInstanceOf(MeldungException.class);
        resetService.einloesen(token, "neu");
        assertThat(passwordIs("neu")).isTrue();
        assertThat(resetService.istGueltig(token)).isFalse();
        assertThatThrownBy(() -> resetService.einloesen(token, "nochmal")).isInstanceOf(MeldungException.class);
        assertThat(passwordIs("neu")).isTrue();
    }

    @Test
    void resetLinkExpiresAfterAnHourAndANewOneNeedsFiveMinutes() {
        String token = requestToken();
        resetService.anfordern(manager.getEmail());
        sent(1);

        PasswordReset reset = resets.findById(manager.getId()).orElseThrow();
        reset.setCreatedAt(LocalDateTime.now(BERLIN).minusMinutes(61));
        resets.save(reset);
        assertThat(resetService.istGueltig(token)).isFalse();
        assertThatThrownBy(() -> resetService.einloesen(token, "neu")).isInstanceOf(MeldungException.class);

        resetService.anfordern(manager.getEmail());
        sent(2);
    }

    @Test
    void unknownAmbiguousOrAddresslessAccountsGetNoMail() {
        User twin = user(club, Role.MANAGER);
        twin.setEmail(manager.getEmail());
        users.save(twin);
        resetService.anfordern(manager.getEmail());
        resetService.anfordern("gibt es nicht");
        resetService.anfordern(user(club, Role.MANAGER).getUsername());
        resetService.anfordern(" ");
        nothingSent();
    }

    @Test
    void changingTheAddressInvalidatesTheLinkAndTakenAddressesAreRefused() {
        String token = requestToken();
        User other = withEmail(user(club, Role.MANAGER));
        assertThatThrownBy(() -> userService.updateProfile(manager.getId(), "H", "H", other.getEmail()))
                .isInstanceOf(MeldungException.class);
        assertThat(resetService.istGueltig(token)).isTrue();
        userService.updateProfile(manager.getId(), "H", "H", UUID.randomUUID() + "@example.org");
        assertThat(resetService.istGueltig(token)).isFalse();
    }
}
